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
import org.jetbrains.exposed.sql.transactions.transaction
import java.time.LocalDate
import java.time.format.DateTimeFormatter


fun main() = application {
    initDatabase()

    Window(onCloseRequest = ::exitApplication, title = "МЧС - Учёт прыжков") {
        MaterialTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                var currentScreen by remember { mutableStateOf("start") }
                var selectedReportDate by remember { mutableStateOf("") }
                var selectedReportId by remember { mutableStateOf(0) }

                when (currentScreen) {
                    "start" -> StartScreen(
                        onNewMonthReport = { currentScreen = "newMonthReport" },
                        onNewDayReport = { currentScreen = "newDayReport" },
                        onEditPersons = { currentScreen = "editPersons" },
                        onOpenReport = { reportName ->
                            selectedReportDate = reportName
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
                                Persons.deleteWhere { Persons.id eq id }
                            }
                            currentScreen = "editPersons"
                        }
                    )
                    "openDayReport" -> {
                        DayReportScreen(
                            selectedDate = selectedReportDate,
                            onSave = { _, rows ->
                                transaction {
                                    SkydivingDay.deleteWhere { SkydivingDay.date eq selectedReportDate }
                                    rows.forEach { row ->
                                        SkydivingDay.insert {
                                            it[SkydivingDay.personID] = row.personId
                                            it[SkydivingDay.date] = selectedReportDate
                                            it[SkydivingDay.exercise] = row.exercise
                                            it[SkydivingDay.count] = row.count
                                            it[SkydivingDay.numScoreAll] = row.totalAll
                                            it[SkydivingDay.numScoreYear] = row.totalYear
                                            it[SkydivingDay.numScorePay] = row.totalPay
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
                                selectedDate = selectedDate!!.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")),
                                onSave = { name, rows ->
                                    transaction {
                                        // Сначала удаляем старые записи за эту дату
                                        SkydivingDay.deleteWhere { SkydivingDay.date eq name }
                                        // Сохраняем новые
                                        rows.forEach { row ->
                                            SkydivingDay.insert {
                                                it[SkydivingDay.personID] = row.personId
                                                it[SkydivingDay.date] = name
                                                it[SkydivingDay.exercise] = row.exercise
                                                it[SkydivingDay.count] = row.count
                                                it[SkydivingDay.numScoreAll] = row.totalAll
                                                it[SkydivingDay.numScoreYear] = row.totalYear
                                                it[SkydivingDay.numScorePay] = row.totalPay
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