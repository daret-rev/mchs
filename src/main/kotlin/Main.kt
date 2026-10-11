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
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.ui.unit.dp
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

fun main() = application {
    initDatabase()

    Window(onCloseRequest = ::exitApplication, title = "МЧС - Учёт прыжков") {
        MaterialTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                var currentScreen by remember { mutableStateOf("start") }
                var selectedReportDate by remember { mutableStateOf<LocalDate?>(null) }
                var selectedReportId by remember { mutableStateOf(0) }

                when (currentScreen) {
                    "start" -> StartScreen(
                        onNewMonthReport = { currentScreen = "newMonthReport" },
                        onNewDayReport = { currentScreen = "newDayReport" },
                        onEditPersons = { currentScreen = "editPersons" },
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