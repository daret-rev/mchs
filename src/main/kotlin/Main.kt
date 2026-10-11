package com.dar.daret_rev


import androidx.compose.foundation.layout.Column
import com.dar.daret_rev.database.initDatabase
import com.dar.daret_rev.ui.screens.EditPersonsScreen
import com.dar.daret_rev.models.Persons
import com.dar.daret_rev.ui.screens.DayReportScreen
import com.dar.daret_rev.ui.DatePickerDialog
import com.dar.daret_rev.models.SkydivingDay


import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.dar.daret_rev.ui.screens.StartScreen
import com.dar.daret_rev.ui.screens.MonthlyReportScreen
import com.dar.daret_rev.ui.screens.HelpScreen
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.lightColors
import androidx.compose.material.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isUnspecified
import java.util.prefs.Preferences
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private fun saveDayReport(date: LocalDate, rows: List<com.dar.daret_rev.ui.screens.DayReportRow>) {
    transaction {
        val affectedPersonIds = (SkydivingDay.select { SkydivingDay.date eq date }
            .map { it[SkydivingDay.personID] } + rows.map { it.personId }).toSet()

        SkydivingDay.deleteWhere { SkydivingDay.date eq date }

        rows.forEach { row ->
            val person = Persons.select { Persons.id eq row.personId }.single()
            require(date >= person[Persons.addedDate]) {
                "Сотрудник ${person[Persons.name]} добавлен позже даты отчёта"
            }
            SkydivingDay.insert {
                it[SkydivingDay.personID] = row.personId
                it[SkydivingDay.date] = date
                it[SkydivingDay.exercise] = row.exercise
                it[SkydivingDay.count] = row.count
                it[SkydivingDay.complexities] = row.complexities
                it[SkydivingDay.numScoreAll] = row.totalAll
                it[SkydivingDay.numScoreYear] = row.totalYear
                it[SkydivingDay.numScorePay] = row.complexities.toString()
            }
        }

        affectedPersonIds.forEach { personId ->
            val person = Persons.select { Persons.id eq personId }.single()
            var totalJumps = person[Persons.scoreOfSkydiving]
            val jumpsByYear = mutableMapOf<Int, Int>()
            val personReports = SkydivingDay.select { SkydivingDay.personID eq personId }
                .toList()
                .sortedWith(compareBy({ it[SkydivingDay.date] }, { it[SkydivingDay.dayID] }))

            personReports.forEach { report ->
                val reportDate = report[SkydivingDay.date]
                val count = report[SkydivingDay.count]
                val yearTotal = jumpsByYear.getOrDefault(reportDate.year, 0)
                val allRange = formatRange(totalJumps + 1, totalJumps + count)
                val yearRange = formatRange(yearTotal + 1, yearTotal + count)

                SkydivingDay.update({ SkydivingDay.dayID eq report[SkydivingDay.dayID] }) {
                    it[SkydivingDay.numScoreAll] = allRange
                    it[SkydivingDay.numScoreYear] = yearRange
                    it[SkydivingDay.numScorePay] = report[SkydivingDay.complexities].toString()
                }
                totalJumps += count
                jumpsByYear[reportDate.year] = yearTotal + count
            }
        }
    }
}

private fun formatRange(first: Int, last: Int): String =
    if (first == last) first.toString() else "$first-$last"

private fun TextStyle.scaled(scale: Float) = copy(
    fontSize = if (fontSize.isUnspecified) fontSize else fontSize * scale,
    lineHeight = if (lineHeight.isUnspecified) lineHeight else lineHeight * scale
)

private fun scaledTypography(scale: Float): androidx.compose.material.Typography {
    val base = androidx.compose.material.Typography()
    return androidx.compose.material.Typography(
        h1 = base.h1.scaled(scale),
        h2 = base.h2.scaled(scale),
        h3 = base.h3.scaled(scale),
        h4 = base.h4.scaled(scale),
        h5 = base.h5.scaled(scale),
        h6 = base.h6.scaled(scale),
        subtitle1 = base.subtitle1.scaled(scale),
        subtitle2 = base.subtitle2.scaled(scale),
        body1 = base.body1.scaled(scale),
        body2 = base.body2.scaled(scale),
        button = base.button.scaled(scale),
        caption = base.caption.scaled(scale),
        overline = base.overline.scaled(scale)
    )
}

fun main() = application {
    initDatabase()
    val preferences = remember { Preferences.userNodeForPackage(Persons::class.java) }
    var fontScale by remember { mutableStateOf(preferences.getFloat("fontScale", 1f)) }

    Window(onCloseRequest = ::exitApplication, title = "МЧС - Учёт прыжков") {
        MaterialTheme(
            colors = lightColors(
                primary = Color(0xFF003B71),
                primaryVariant = Color(0xFF00264D),
                secondary = Color(0xFFC8102E),
                background = Color(0xFFF3F5F7),
                surface = Color(0xFFFFFFFF)
            ),
            shapes = Shapes(
                small = RoundedCornerShape(10.dp),
                medium = RoundedCornerShape(14.dp),
                large = RoundedCornerShape(18.dp)
            ),
            typography = scaledTypography(fontScale)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colors.background
            ) {
                var currentScreen by remember { mutableStateOf("start") }
                var selectedReportDate by remember { mutableStateOf<LocalDate?>(null) }
                var selectedReportId by remember { mutableStateOf(0) }

                when (currentScreen) {
                    "start" -> StartScreen(
                        onNewMonthReport = { currentScreen = "newMonthReport" },
                        onNewDayReport = { currentScreen = "newDayReport" },
                        onEditPersons = { currentScreen = "editPersons" },
                        onOpenHelp = { currentScreen = "help" },
                        fontScale = fontScale,
                        onFontScaleChange = {
                            fontScale = it
                            preferences.putFloat("fontScale", it)
                        },
                        onOpenReport = { reportName ->
                            selectedReportDate = LocalDate.parse(reportName, DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                            currentScreen = "openDayReport"
                        }
                    )
                    "newReport" -> {
                        // TODO: экран создания отчёта
                        Text("Экран создания отчёта (в разработке)")
                    }
                    "newMonthReport" -> MonthlyReportScreen(
                        onBack = { currentScreen = "start" }
                    )
                    "help" -> HelpScreen(
                        onBack = { currentScreen = "start" }
                    )
                    "editPersons" -> EditPersonsScreen(
                        onBack = { currentScreen = "start" },
                        onEditEmployee = { id -> /* TODO: диалог редактирования */ },
                        onDeleteEmployee = { id ->
                            transaction {
                                SkydivingDay.deleteWhere { SkydivingDay.personID eq id }
                                Persons.deleteWhere { Persons.id eq id }
                            }
                            currentScreen = "editPersons"
                        }
                    )
                    "openDayReport" -> {
                        DayReportScreen(
                            selectedDate = selectedReportDate!!,
                            onSave = { date, rows ->
                                saveDayReport(date, rows)
                                currentScreen = "start"
                            },
                            onBack = { currentScreen = "start" }
                        )
                    }
                    "newDayReport" -> {
                        var showDatePicker by remember { mutableStateOf(true) }
                        var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
                        var showDebugDialog by remember { mutableStateOf(false) }
                        var debugMessage by remember { mutableStateOf("") }

                        if (showDatePicker) {
                            DatePickerDialog(
                                onDateSelected = { date ->
                                    selectedDate = date
                                    showDatePicker = false
                                    debugMessage = "Выбрана дата: ${date.toString()}"
                                    showDebugDialog = true
                                },
                                onDismiss = { currentScreen = "start" }
                            )
                        } else if (selectedDate != null) {
                            DayReportScreen(
                                selectedDate = selectedDate!!,
                                onSave = { date, rows ->
                                    saveDayReport(date, rows)
                                    currentScreen = "start"
                                },
                                onBack = { currentScreen = "start" }
                            )
                        }

                        if (showDebugDialog) {
                            AlertDialog(
                                onDismissRequest = { showDebugDialog = false },
                                title = { Text("Отладка") },
                                text = { Text(debugMessage) },
                                confirmButton = {
                                    TextButton(onClick = { showDebugDialog = false }) {
                                        Text("OK")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}