package com.dar.daret_rev.utils

import com.dar.daret_rev.models.Persons
import com.dar.daret_rev.models.SkydivingDay
import org.apache.poi.xwpf.usermodel.XWPFDocument
import org.apache.poi.xwpf.usermodel.XWPFParagraph
import org.apache.poi.xwpf.usermodel.XWPFTable
import org.apache.poi.xwpf.usermodel.XWPFTableCell
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTrPr
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblWidth
import java.io.File
import java.math.BigInteger
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private data class ReportPerson(
    val id: Int,
    val name: String,
    val position: String,
    val startingJumps: Int
)

private data class JumpEntry(
    val id: Int,
    val personId: Int,
    val date: LocalDate,
    val exercise: String,
    val count: Int,
    val complexities: Int
)

private data class NumberedJumpEntry(
    val entry: JumpEntry,
    val allRange: String,
    val yearRange: String
)

object MonthlyReportService {
    private const val TEMPLATE_PATH = "/templates/monthly-report-template.docx"
    private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yy")
    private val dateInWordsFormatter = DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("ru"))

    fun generate(year: Int, month: Month, destination: File) {
        val monthStart = LocalDate.of(year, month, 1)
        val (people, historyByPerson) = transaction {
            val peopleById = Persons.selectAll().associate {
                it[Persons.id] to ReportPerson(
                    id = it[Persons.id],
                    name = it[Persons.name],
                    position = it[Persons.position],
                    startingJumps = it[Persons.scoreOfSkydiving]
                )
            }
            val history = SkydivingDay.selectAll()
                .map {
                    JumpEntry(
                        id = it[SkydivingDay.dayID],
                        personId = it[SkydivingDay.personID],
                        date = it[SkydivingDay.date],
                        exercise = it[SkydivingDay.exercise],
                        count = it[SkydivingDay.count],
                        complexities = it[SkydivingDay.complexities]
                    )
                }
                .filter { it.count > 0 }
                .groupBy { it.personId }
            peopleById to history
        }

        val reportData = historyByPerson.mapNotNull { (personId, history) ->
            val person = people[personId] ?: error("Не найден сотрудник с id=$personId")
            var allJumps = person.startingJumps
            val yearTotals = mutableMapOf<Int, Int>()

            val monthEntries = history
                .sortedWith(compareBy(JumpEntry::date, JumpEntry::id))
                .mapNotNull { entry ->
                    val yearTotal = yearTotals.getOrDefault(entry.date.year, 0)
                    val numbered = NumberedJumpEntry(
                        entry = entry,
                        allRange = formatRange(allJumps + 1, allJumps + entry.count),
                        yearRange = formatRange(yearTotal + 1, yearTotal + entry.count)
                    )

                    allJumps += entry.count
                    yearTotals[entry.date.year] = yearTotal + entry.count

                    numbered.takeIf { entry.date.year == year && entry.date.month == month }
                }

            if (monthEntries.isEmpty()) null else person to monthEntries
        }.sortedBy { it.first.name }

        require(reportData.isNotEmpty()) {
            "За ${month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.forLanguageTag("ru"))} " +
                "$year года нет сохранённых дневных отчётов."
        }

        val periodStart = reportData.flatMap { it.second }.minOf { it.entry.date }
        val periodEnd = reportData.flatMap { it.second }.maxOf { it.entry.date }
        val templateStream = MonthlyReportService::class.java.getResourceAsStream(TEMPLATE_PATH)
            ?: error("Не найден шаблон месячного рапорта: $TEMPLATE_PATH")

        destination.parentFile?.mkdirs()
        templateStream.use { input ->
            XWPFDocument(input).use { document ->
                val intro = document.paragraphs.firstOrNull {
                    it.text.startsWith("В соответствии с пунктами")
                } ?: error("В шаблоне не найден вводный текст рапорта")
                replaceParagraphText(
                    intro,
                    "В соответствии с пунктами 24,25,26  Приложения № 2 приказа МЧС России " +
                        "от 14.12.2019 № 747 «Вопросы оплаты труда работников органов, организаций " +
                        "(учреждений) и подразделений системы МЧС России» за выполнение трудовых обязанностей, " +
                        "которые связаны с систематическим выполнением прыжков с парашютом, прошу Вас, " +
                        "произвести выплату за период с ${dateInWordsFormatter.format(periodStart)} " +
                        "по ${dateInWordsFormatter.format(periodEnd)} $year года работникам поисково-спасательного " +
                        "отряда (с. Ракитное, Хабаровский муниципальный район)  Главного  управления МЧС России " +
                        "по Хабаровскому краю согласно плановых таблиц:"
                )

                val table = document.tables.firstOrNull()
                    ?: error("В шаблоне не найдена таблица рапорта")
                fillReportTable(table, reportData)
                destination.outputStream().use(document::write)
            }
        }
    }

    private fun fillReportTable(
        table: XWPFTable,
        reportData: List<Pair<ReportPerson, List<NumberedJumpEntry>>>
    ) {
        require(table.numberOfRows >= 4) { "В шаблоне отсутствуют строки заголовка или пример строки сотрудника" }

        val templateRow = table.getRow(3)
        val rowProperties = templateRow.ctRow.trPr?.copy() as? CTTrPr
        val cellProperties = templateRow.tableCells.map { cell ->
            cell.ctTc.tcPr?.copy() as? CTTcPr
        }
        val paragraphProperties = templateRow.tableCells.map { cell ->
            cell.paragraphs.firstOrNull()?.ctp?.pPr?.copy() as? CTPPr
        }
        while (table.numberOfRows > 3) {
            table.removeRow(3)
        }

        reportData.forEachIndexed { index, (person, entries) ->
            val row = table.createRow()
            while (row.tableCells.size < 8) {
                row.createCell()
            }
            rowProperties?.let { row.ctRow.trPr = it.copy() as CTTrPr }
            val cells = row.tableCells
            require(cells.size == 8) {
                "В строке шаблона ожидалось 8 столбцов, найдено ${cells.size}"
            }
            cells.forEachIndexed { cellIndex, cell ->
                cellProperties[cellIndex]?.let { cell.ctTc.tcPr = it.copy() as CTTcPr }
                if (index == 0) {
                    val margins = cell.ctTc.tcPr.tcMar ?: cell.ctTc.tcPr.addNewTcMar()
                    val topMargin = if (margins.isSetTop) margins.top else margins.addNewTop()
                    topMargin.w = BigInteger.valueOf(120)
                    topMargin.type = STTblWidth.DXA
                }
            }
            cells[1].verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER

            val jumpTotal = entries.sumOf { it.entry.count }
            val complexityTotal = entries.sumOf { it.entry.complexities }
            val payTotals = entries.map { it.yearRange }

            setCellLines(cells[0], listOf((index + 1).toString(), ""), paragraphProperties[0])
            setCellLines(
                cells[1],
                formatPersonName(person.name, person.position).split("\n") + "",
                paragraphProperties[1]
            )
            setCellLines(cells[2], entries.map { it.entry.date.format(dateFormatter) } + "", paragraphProperties[2])
            setCellLines(cells[3], entries.map { it.entry.exercise } + "", paragraphProperties[3])
            setCellLines(cells[4], entries.map { it.allRange } + "", paragraphProperties[4])
            setCellLines(cells[5], entries.map { it.yearRange } + "", paragraphProperties[5])
            setCellLines(cells[6], payTotals + "", paragraphProperties[6])
            setCellLines(
                cells[7],
                entries.map { "${it.entry.count}/${it.entry.complexities}" } + "$jumpTotal/$complexityTotal",
                paragraphProperties[7],
                boldLastLine = true
            )
        }
    }

    private fun setCellLines(
        cell: XWPFTableCell,
        lines: List<String>,
        paragraphProperties: CTPPr?,
        boldLastLine: Boolean = false
    ) {
        require(lines.isNotEmpty())
        while (cell.paragraphs.isNotEmpty()) {
            cell.removeParagraph(cell.paragraphs.lastIndex)
        }
        val paragraph = cell.addParagraph()
        paragraphProperties?.let { paragraph.ctp.pPr = it.copy() as CTPPr }
        lines.forEachIndexed { index, line ->
            val run = paragraph.createRun()
            run.setText(line)
            if (boldLastLine && index == lines.lastIndex) {
                run.isBold = true
            }
            if (index < lines.lastIndex) {
                run.addBreak()
            }
        }
    }

    private fun replaceParagraphText(paragraph: XWPFParagraph, text: String) {
        while (paragraph.runs.isNotEmpty()) {
            paragraph.removeRun(paragraph.runs.lastIndex)
        }
        paragraph.createRun().setText(text)
    }

    private fun formatPersonName(name: String, position: String): String {
        val parts = name.trim().split(Regex("\\s+"))
        val shortName = if (parts.size >= 2) {
            "${parts[0]} ${parts[1].first()}." +
                (parts.getOrNull(2)?.let { "${it.first()}." } ?: "")
        } else {
            name
        }
        return if (position.isNotBlank()) {
            "$shortName\n($position)"
        } else {
            shortName
        }
    }

    private fun formatRange(first: Int, last: Int): String =
        if (first == last) first.toString() else "$first-$last"
}
