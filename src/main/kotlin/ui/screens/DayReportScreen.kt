package com.dar.daret_rev.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.exposed.sql.transactions.transaction
import com.dar.daret_rev.models.Persons
import com.dar.daret_rev.models.SkydivingDay
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.and
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class DayReportRow(
    val tempId: Int,
    var personId: Int,
    var personName: String,
    var exercise: String,
    var count: Int,
    var complexities: Int = 0,
    var totalAll: String = "",
    var totalYear: String = "",
    var totalPay: String = "",
    var isChanged: Boolean = false
)

private data class TotalsBeforeDate(
    val allJumps: Int,
    val jumpsThisYear: Int
)

@Composable
fun DayReportScreen(
    selectedDate: LocalDate,
    onSave: (LocalDate, List<DayReportRow>) -> Unit,
    onBack: () -> Unit
) {
    var rows by remember { mutableStateOf<List<DayReportRow>>(emptyList()) }
    var showAddPersonDialog by remember { mutableStateOf(false) }
    var showBackDialog by remember { mutableStateOf(false) }
    var loadWarning by remember { mutableStateOf<String?>(null) }
    var nextTempId by remember { mutableStateOf(1) }
    val lazyListState = rememberLazyListState()


    // Загрузка сотрудников
    val persons = remember(selectedDate) {
        transaction {
            Persons.selectAll().associate {
                it[Persons.id] to (it[Persons.name] to it[Persons.addedDate])
            }
        }
    }

    val totalsBeforeDate = remember(selectedDate) {
        transaction {
            val startingTotals = Persons.selectAll().associate {
                it[Persons.id] to it[Persons.scoreOfSkydiving]
            }
            val previousReports = SkydivingDay.selectAll()
                .filter { it[SkydivingDay.date] < selectedDate }
            val previousByPerson = previousReports.groupBy { it[SkydivingDay.personID] }

            startingTotals.mapValues { (personId, startingTotal) ->
                val personReports = previousByPerson[personId].orEmpty()
                TotalsBeforeDate(
                    allJumps = startingTotal + personReports.sumOf { it[SkydivingDay.count] },
                    jumpsThisYear = personReports
                        .filter { it[SkydivingDay.date].year == selectedDate.year }
                        .sumOf { it[SkydivingDay.count] }
                )
            }
        }
    }

    // загрузка данных
    LaunchedEffect(selectedDate) {
        val (existingRows, removedRows) = transaction {
            val peopleById = Persons.selectAll().associate {
                it[Persons.id] to it[Persons.name]
            }
            val reportRows = SkydivingDay.select { SkydivingDay.date eq selectedDate }.toList()
            val orphanedRows = reportRows.filter { it[SkydivingDay.personID] !in peopleById }
            orphanedRows.forEach { orphanedRow ->
                SkydivingDay.deleteWhere { SkydivingDay.dayID eq orphanedRow[SkydivingDay.dayID] }
            }

            val existingRows = reportRows.mapNotNull { report ->
                val personName = peopleById[report[SkydivingDay.personID]] ?: return@mapNotNull null
                DayReportRow(
                    tempId = report[SkydivingDay.dayID],
                    personId = report[SkydivingDay.personID],
                    personName = personName,
                    exercise = report[SkydivingDay.exercise],
                    count = report[SkydivingDay.count],
                    complexities = report[SkydivingDay.complexities],
                    totalAll = report[SkydivingDay.numScoreAll],
                    totalYear = report[SkydivingDay.numScoreYear],
                    totalPay = report[SkydivingDay.numScorePay],
                    isChanged = true
                )
            }.sortedBy { it.personName }
            existingRows to orphanedRows.size
        }
        rows = existingRows
        nextTempId = (existingRows.maxOfOrNull { it.tempId } ?: 0) + 1
        loadWarning = if (removedRows > 0) {
            "Найдено записей для уже удалённых сотрудников: $removedRows. " +
                "Такие строки удалены. Остальные данные отчёта отображены."
        } else {
            null
        }
    }

    // Функция пересчёта сумм для человека
    fun recalculateTotals(personId: Int, currentCount: Int): Triple<String, String, String> {
        val person = transaction {
            Persons.select { Persons.id eq personId }.single()
        }

        val currentTotal = person[Persons.scoreOfSkydiving]
        val currentYearTotal = person[Persons.scoreOfSkydivingYear]

        val newTotalAll = if (currentCount == 1) {
            "${currentTotal + 1}"
        } else {
            "${currentTotal + 1}-${currentTotal + currentCount}"
        }

        val newTotalYear = if (currentCount == 1) {
            "${currentYearTotal + 1}"
        } else {
            "${currentYearTotal + 1}-${currentYearTotal + currentCount}"
        }

        val newTotalPay = if (currentCount == 1) {
            "${currentYearTotal + 1}"
        } else {
            "${currentYearTotal + 1}-${currentYearTotal + currentCount}"
        }

        return Triple(newTotalAll, newTotalYear, newTotalPay)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Верхнее меню
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (rows.isNotEmpty()) {
                        showBackDialog = true
                    } else {
                        onBack()
                    }
                }
            ) {
                Text("← Назад")
            }
            val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
            Text("Отчёт за день: ${selectedDate.format(dateFormatter)}", style = MaterialTheme.typography.h6)
            /*
            // Кнопка "Сохранить" в верхнем меню
            Button(
                onClick = {
                    saveAndRecalc(
                        selectedDate = selectedDate,
                        rows = rows,
                        changesMap = changesMap,
                        onSave = onSave,
                        onRecalc = { date, map -> RecalcService.recalculate(date, map) },
                        onClose = onBack
                    )
                }
            ) { Text("Сохранить") }
             */
        }

        Spacer(Modifier.height(16.dp))

        // Таблица
        Card(
            modifier = Modifier.fillMaxSize(),
            elevation = 4.dp,
            shape = RoundedCornerShape(8.dp)
        ) {
            Column {
                // Заголовки с границами
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colors.primary)
                        .border(1.dp, Color.Black),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text("№", modifier = Modifier.weight(0.5f).border(1.dp, Color.Black).padding(10.dp), color = Color.White, style = MaterialTheme.typography.body2)
                    Text("Фамилия И.О.", modifier = Modifier.weight(2f).border(1.dp, Color.Black).padding(10.dp), color = Color.White, style = MaterialTheme.typography.body2)
                    Text("№ упр.", modifier = Modifier.weight(1.5f).border(1.dp, Color.Black).padding(10.dp), color = Color.White, style = MaterialTheme.typography.body2)
                    Text("Прыжки", modifier = Modifier.weight(1f).border(1.dp, Color.Black).padding(10.dp), color = Color.White, style = MaterialTheme.typography.body2)
                    Text("Сложности", modifier = Modifier.weight(1f).border(1.dp, Color.Black).padding(10.dp), color = Color.White, style = MaterialTheme.typography.body2)
                    Text("Всего", modifier = Modifier.weight(1f).border(1.dp, Color.Black).padding(10.dp), color = Color.White, style = MaterialTheme.typography.body2)
                    Text("В году", modifier = Modifier.weight(1f).border(1.dp, Color.Black).padding(10.dp), color = Color.White, style = MaterialTheme.typography.body2)
                    Text("К оплате", modifier = Modifier.weight(1f).border(1.dp, Color.Black).padding(10.dp), color = Color.White, style = MaterialTheme.typography.body2)
                    Text("", modifier = Modifier.weight(0.5f).border(1.dp, Color.Black).padding(10.dp), color = Color.White, style = MaterialTheme.typography.body2)
                }

                // Строки таблицы
                LazyColumn(state = lazyListState) {
                    itemsIndexed(rows.map { row ->
                        val baseline = totalsBeforeDate[row.personId]
                        if (baseline == null || row.count <= 0) {
                            row.copy(totalAll = "", totalYear = "", totalPay = row.complexities.toString())
                        } else {
                            row.copy(
                                totalAll = formatRange(baseline.allJumps + 1, baseline.allJumps + row.count),
                                totalYear = formatRange(
                                    baseline.jumpsThisYear + 1,
                                    baseline.jumpsThisYear + row.count
                                ),
                                totalPay = row.complexities.toString()
                            )
                        }
                    }) { index, row ->
                        TableRow(
                            index = index + 1,
                            row = row,
                            onMoveUp = {
                                if (index > 0) {
                                    rows = rows.toMutableList().apply {
                                        val temp = this[index]
                                        this[index] = this[index - 1]
                                        this[index - 1] = temp
                                    }
                                }
                            },
                            onMoveDown = {
                                if (index < rows.size - 1) {
                                    rows = rows.toMutableList().apply {
                                        val temp = this[index]
                                        this[index] = this[index + 1]
                                        this[index + 1] = temp
                                    }
                                }
                            },
                            onUpdate = { updatedRow ->
                                rows = rows.mapIndexed { i, r ->
                                    if (i == index) updatedRow else r
                                }
                            },
                            onDelete = {
                                rows = rows.filterIndexed { i, _ -> i != index }
                            },
                            onComplexitiesChange = { complexities ->
                                rows = rows.mapIndexed { i, r ->
                                    if (i == index) r.copy(complexities = complexities) else r
                                }
                            },
                            onCountChange = { newCount ->
                                rows = rows.mapIndexed { i, r ->
                                    if (i == index) r.copy(count = newCount) else r
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    loadWarning?.let { message ->
        AlertDialog(
            onDismissRequest = { loadWarning = null },
            title = { Text("Отчёт восстановлен") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { loadWarning = null }) {
                    Text("Понятно")
                }
            }
        )
    }

    // Диалог добавления человека
    if (showAddPersonDialog) {
        AlertDialog(
            onDismissRequest = { showAddPersonDialog = false },
            title = { Text("Выберите сотрудника") },
            text = {
                Column {
                    persons.forEach { (id, person) ->
                        val (name, addedDate) = person
                        if (selectedDate >= addedDate && rows.none { it.personId == id }) {
                            TextButton(
                                onClick = {
                                    val newRow = DayReportRow(
                                        tempId = nextTempId,
                                        personId = id,
                                        personName = name,
                                        exercise = "",
                                        count = 0,
                                        complexities = 0,
                                        totalAll = "",
                                        totalYear = "",
                                        totalPay = ""
                                    )
                                    rows = (rows + newRow).sortedBy { it.personName }
                                    nextTempId++
                                    showAddPersonDialog = false
                                }
                            ) {
                                Text(name)
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddPersonDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    // Диалог подтверждения выхода
    if (showBackDialog) {
        AlertDialog(
            onDismissRequest = { showBackDialog = false },
            title = { Text("Несохранённые изменения") },
            text = { Text("Сохранить изменения перед выходом?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        saveAndRecalc(
                            selectedDate = selectedDate,
                            rows = rows,
                            onSave = onSave,
                            onClose = { showBackDialog = false; onBack() }
                        )
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colors.primary)
                ) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showBackDialog = false
                            onBack()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colors.secondary)
                    ) {
                        Text("Не сохранять")
                    }
                    TextButton(
                        onClick = { showBackDialog = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.Gray)
                    ) {
                        Text("Отмена")
                    }
                }
            }
        )
    }

    // Кнопка добавления
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomEnd
    ) {
        FloatingActionButton(
            onClick = { showAddPersonDialog = true },
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(Icons.Default.Add, null)
        }
    }
}

@Composable
fun TableHeaderCell(text: String, weight: Float) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth(weight)
            .border(1.dp, Color.Black)
            .padding(8.dp),
        color = Color.White
    )
}

@Composable
fun TableRow(
    index: Int,
    row: DayReportRow,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onUpdate: (DayReportRow) -> Unit,
    onDelete: () -> Unit,
    onComplexitiesChange: (Int) -> Unit,
    onCountChange: (Int) -> Unit
) {
    key(row.tempId) {
        var localExercise by remember { mutableStateOf(row.exercise) }
        var localCount by remember { mutableStateOf(row.count.toString()) }
        var localComplexities by remember { mutableStateOf(row.complexities.toString()) }
        var isCountError by remember { mutableStateOf(false) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, Color.LightGray),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // №
            Text(
                text = index.toString(),
                modifier = Modifier
                    .weight(0.5f)
                    .padding(8.dp)
            )

            VerticalDivider(height = 48.dp)

            // Фамилия
            Text(
                text = row.personName,
                modifier = Modifier
                    .weight(2f)
                    .padding(8.dp)
            )

            VerticalDivider(height = 48.dp)

            // № упр.
            OutlinedTextField(
                value = localExercise,
                onValueChange = {
                    localExercise = it
                    onUpdate(row.copy(exercise = it))
                },
                modifier = Modifier
                    .weight(1.5f)
                    .padding(4.dp),
                singleLine = true,
                placeholder = { Text("8,12,26", style = MaterialTheme.typography.body2) },
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                )
            )

            VerticalDivider(height = 48.dp)

            // Кол-во
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(4.dp)
            ) {
                OutlinedTextField(
                    value = localCount,
                    onValueChange = {
                        localCount = it
                        val countInt = it.toIntOrNull() ?: 0
                        isCountError = countInt <= 0
                        if (!isCountError) {
                            onCountChange(countInt)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = isCountError,
                    placeholder = { Text("4", style = MaterialTheme.typography.body2) },
                    colors = TextFieldDefaults.outlinedTextFieldColors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
                if (isCountError) {
                    Text(text = "> 0", color = MaterialTheme.colors.error, style = MaterialTheme.typography.body2)
                }
            }

            VerticalDivider(height = 48.dp)

            OutlinedTextField(
                value = localComplexities,
                onValueChange = { value ->
                    localComplexities = value
                    value.toIntOrNull()?.takeIf { it >= 0 }?.let { onComplexitiesChange(it) }
                },
                modifier = Modifier.weight(1f).padding(4.dp),
                singleLine = true,
                placeholder = { Text("8", style = MaterialTheme.typography.body2) },
                isError = localComplexities.toIntOrNull()?.let { it < 0 } ?: true
            )

            VerticalDivider(height = 48.dp)

            // Всего
            Text(
                text = row.totalAll,
                modifier = Modifier
                    .weight(1f)
                    .padding(8.dp)
            )

            VerticalDivider(height = 48.dp)

            // В году
            Text(
                text = row.totalYear,
                modifier = Modifier
                    .weight(1f)
                    .padding(8.dp)
            )

            VerticalDivider(height = 48.dp)

            // К оплате
            Text(
                text = row.totalPay,
                modifier = Modifier
                    .weight(1f)
                    .padding(8.dp)
            )

            VerticalDivider(height = 48.dp)

            // Кнопки
            Column(
                modifier = Modifier
                    .weight(0.5f)
                    .padding(4.dp)
            ) {
                /*
                IconButton(onClick = onMoveUp, modifier = Modifier.size(24.dp)) {
                    Text("▲", fontSize = 12.sp)
                }
                IconButton(onClick = onMoveDown, modifier = Modifier.size(24.dp)) {
                    Text("▼", fontSize = 12.sp)
                }
                 */
                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun VerticalDivider(height: Dp) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(height)
            .background(Color.LightGray)
    )
}

fun saveAndRecalc(
    selectedDate: LocalDate,
    rows: List<DayReportRow>,
    onSave: (LocalDate, List<DayReportRow>) -> Unit,
    onClose: () -> Unit
) {
    onSave(selectedDate, rows)
    onClose()
}

fun shiftRange(range: String, delta: Int): String {
    if (range.isEmpty()) return ""
    val parts = range.split("-")
    return if (parts.size == 1) {
        val num = parts[0].toIntOrNull() ?: return range
        (num + delta).toString()  // было num - delta
    } else {
        val start = parts[0].toIntOrNull() ?: return range
        val end = parts[1].toIntOrNull() ?: return range
        "${start + delta}-${end + delta}"
    }
}

private fun formatRange(first: Int, last: Int): String =
    if (first == last) first.toString() else "$first-$last"