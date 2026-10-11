package com.dar.daret_rev.utils

import com.dar.daret_rev.models.Persons
import com.dar.daret_rev.models.SkydivingDay
import org.apache.poi.xwpf.usermodel.XWPFDocument
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.transactions.transaction
import java.nio.file.Files
import java.time.LocalDate
import java.time.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MonthlyReportServiceTest {
    @Test
    fun `generates selected month with cumulative jump ranges and complexity totals`() {
        val databaseFile = Files.createTempFile("monthly-report-db", ".sqlite")
        Database.connect("jdbc:sqlite:$databaseFile", driver = "org.sqlite.JDBC")
        var personId = 0
        transaction {
            SchemaUtils.create(Persons, SkydivingDay)
            personId = Persons.insert {
                it[name] = "Тестов Иван Петрович"
                it[position] = "Спасатель"
                it[scoreOfSkydiving] = 10
                it[scoreOfSkydivingYear] = 0
                it[scoreOfSkydivingMonth] = 0
                it[addedDate] = LocalDate.of(2025, 1, 1)
            }[Persons.id]
            insertJump(personId, LocalDate.of(2025, 12, 20), 2, 5)
            insertJump(personId, LocalDate.of(2026, 1, 15), 2, 3)
            insertJump(personId, LocalDate.of(2026, 3, 16), 4, 8)
            insertJump(personId, LocalDate.of(2026, 3, 17), 3, 2)
        }

        val output = Files.createTempFile("monthly-report-test", ".docx").toFile()
        try {
            MonthlyReportService.generate(2026, Month.MARCH, output)
            XWPFDocument(output.inputStream()).use { document ->
                val table = document.tables.single()
                assertEquals(4, table.numberOfRows)
                assertEquals(6, table.getRow(0).tableCells.size)
                assertEquals(8, table.getRow(1).tableCells.size)
                assertEquals(8, table.getRow(2).tableCells.size)
                assertEquals(8, table.getRow(3).tableCells.size)
                assertTrue(table.getRow(3).getCell(1).text.contains("Тестов И.П."))
                assertTrue(table.getRow(3).getCell(1).text.contains("(Спасатель)"))
                assertEquals(
                    org.apache.poi.xwpf.usermodel.XWPFTableCell.XWPFVertAlign.CENTER,
                    table.getRow(3).getCell(1).verticalAlignment
                )
                assertEquals(
                    "120",
                    table.getRow(3).getCell(0).ctTc.tcPr.tcMar.top.w.toString()
                )
                assertTrue(table.getRow(0).getCell(4).text.contains("Какие по счету выполнены"))
                assertTrue(table.getRow(1).getCell(4).text.contains("всего"))
                assertTrue(table.getRow(1).getCell(6).text.contains("подлежащие"))
                assertTrue(table.getRow(3).getCell(2).text.contains("16.03.26"))
                assertTrue(table.getRow(3).getCell(2).text.contains("17.03.26"))
                assertTrue(table.getRow(3).getCell(3).text.contains("8,12,26"))
                assertTrue(table.getRow(3).getCell(4).text.contains("15-18"), table.getRow(3).getCell(4).text)
                assertTrue(table.getRow(3).getCell(4).text.contains("19-21"))
                assertTrue(table.getRow(3).getCell(5).text.contains("3-6"))
                assertTrue(table.getRow(3).getCell(5).text.contains("7-9"))
                assertTrue(table.getRow(3).getCell(6).text.contains("3-6"))
                assertTrue(table.getRow(3).getCell(6).text.contains("7-9"))
                assertTrue(table.getRow(3).getCell(7).text.contains("4/8"))
                assertTrue(table.getRow(3).getCell(7).text.contains("3/2"))
                assertTrue(table.getRow(3).getCell(7).text.contains("7/10"))
                for (column in 0..6) {
                    assertTrue(
                        table.getRow(3).getCell(column).paragraphs.single().runs.last().text().isEmpty(),
                        "Column $column should have a blank subtotal line"
                    )
                }
                val paymentRuns = table.getRow(3).getCell(7).paragraphs.single().runs
                assertEquals("4/8", paymentRuns[0].text().trim())
                assertEquals("3/2", paymentRuns[1].text().trim())
                assertEquals("7/10", paymentRuns.last().text())
                assertEquals(true, paymentRuns.last().isBold)
                assertEquals(false, paymentRuns[0].isBold)
                val intro = document.paragraphs.single { it.text.startsWith("В соответствии") }
                assertTrue(intro.text.contains("с 16 марта по 17 марта 2026 года"))
            }

        } finally {
            output.delete()
            Files.deleteIfExists(databaseFile)
        }
    }

    private fun insertJump(personId: Int, date: LocalDate, count: Int, complexities: Int) {
        SkydivingDay.insert {
            it[SkydivingDay.personID] = personId
            it[SkydivingDay.date] = date
            it[SkydivingDay.exercise] = "8,12,26"
            it[SkydivingDay.count] = count
            it[SkydivingDay.complexities] = complexities
            it[SkydivingDay.numScoreAll] = ""
            it[SkydivingDay.numScoreYear] = ""
            it[SkydivingDay.numScorePay] = ""
        }
    }
}
