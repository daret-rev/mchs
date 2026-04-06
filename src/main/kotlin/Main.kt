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
                                transaction {
                                    // Сначала получаем старые значения для расчёта дельты
                                    val oldRows = SkydivingDay.select { SkydivingDay.date eq date }.toList()
                                    val oldCounts = oldRows.associate { it[SkydivingDay.personID] to it[SkydivingDay.count] }

                                    // Удаляем старые записи
                                    SkydivingDay.deleteWhere { SkydivingDay.date eq date }

                                    rows.forEach { row ->
                                        SkydivingDay.insert {
                                            it[SkydivingDay.personID] = row.personId
                                            it[SkydivingDay.date] = date
                                            it[SkydivingDay.exercise] = row.exercise
                                            it[SkydivingDay.count] = row.count
                                            it[SkydivingDay.numScoreAll] = row.totalAll
                                            it[SkydivingDay.numScoreYear] = row.totalYear
                                            it[SkydivingDay.numScorePay] = row.totalPay
                                        }

                                        // Расчёт дельты
                                        val oldCount = oldCounts[row.personId] ?: 0
                                        val delta = row.count - oldCount

                                        if (delta != 0) {
                                            val currentPerson = Persons.select { Persons.id eq row.personId }.single()

                                            Persons.update({ Persons.id eq row.personId }) {
                                                it[Persons.scoreOfSkydiving] = currentPerson[Persons.scoreOfSkydiving] + delta
                                            }

                                            if (date.year == LocalDate.now().year) {
                                                Persons.update({ Persons.id eq row.personId }) {
                                                    it[Persons.scoreOfSkydivingYear] = currentPerson[Persons.scoreOfSkydivingYear] + delta
                                                }
                                            }
                                        }
                                    }
                                }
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
                                    transaction {
                                        // Удаляем старые записи за эту дату
                                        SkydivingDay.deleteWhere { SkydivingDay.date eq date }

                                        rows.forEach { row ->
                                            SkydivingDay.insert {
                                                it[SkydivingDay.personID] = row.personId
                                                it[SkydivingDay.date] = date
                                                it[SkydivingDay.exercise] = row.exercise
                                                it[SkydivingDay.count] = row.count
                                                it[SkydivingDay.numScoreAll] = row.totalAll
                                                it[SkydivingDay.numScoreYear] = row.totalYear
                                                it[SkydivingDay.numScorePay] = row.totalPay
                                            }

                                            // Обновляем глобальные счётчики в Persons
                                            val currentPerson = Persons.select { Persons.id eq row.personId }.single()

                                            // Общее количество всегда обновляем
                                            Persons.update({ Persons.id eq row.personId }) {
                                                it[Persons.scoreOfSkydiving] = currentPerson[Persons.scoreOfSkydiving] + row.count
                                            }

                                            // Годовое количество — только если отчёт за текущий год
                                            if (date.year == LocalDate.now().year) {
                                                Persons.update({ Persons.id eq row.personId }) {
                                                    it[Persons.scoreOfSkydivingYear] = currentPerson[Persons.scoreOfSkydivingYear] + row.count
                                                }
                                            }
                                        }
                                    }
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