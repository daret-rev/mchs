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
import androidx.compose.ui.unit.sp
import org.jetbrains.exposed.sql.transactions.transaction
import com.dar.daret_rev.models.Persons
import com.dar.daret_rev.models.SkydivingDay
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class DayReportRow(
    val tempId: Int,
    var personId: Int,
    var personName: String,
    var exercise: String,
    var count: Int,
    var totalAll: String = "",
    var totalYear: String = "",
    var totalPay: String = ""
)

@Composable
fun DayReportScreen(
    selectedDate: String,
    onSave: (String, List<DayReportRow>) -> Unit,
    onBack: () -> Unit
) {
    var rows by remember { mutableStateOf<List<DayReportRow>>(emptyList()) }
    var showAddPersonDialog by remember { mutableStateOf(false) }
    var nextTempId by remember { mutableStateOf(1) }
    val lazyListState = rememberLazyListState()

    // Загрузка сотрудников
    val persons = remember {
        transaction {
            Persons.selectAll().map {
                it[Persons.id] to it[Persons.name]
            }.toMap()
        }
    }

    // загрузка данных
    LaunchedEffect(selectedDate) {
        val existingRows = transaction {
            SkydivingDay.select { SkydivingDay.date eq selectedDate }
                .map {
                    val person = Persons.select { Persons.id eq it[SkydivingDay.personID] }.single()
                    DayReportRow(
                        tempId = it[SkydivingDay.dayID],
                        personId = it[SkydivingDay.personID],
                        personName = person[Persons.name],
                        exercise = it[SkydivingDay.exercise],
                        count = it[SkydivingDay.count],
                        totalAll = it[SkydivingDay.numScoreAll],
                        totalYear = it[SkydivingDay.numScoreYear],
                        totalPay = it[SkydivingDay.numScorePay]
                    )
                }
        }
        rows = existingRows
        nextTempId = (existingRows.maxOfOrNull { it.tempId } ?: 0) + 1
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
            Button(onClick = onBack) {
                Text("← Назад")
            }
            Text("Отчёт за день: $selectedDate", style = MaterialTheme.typography.h6)
            Button(
                onClick = { onSave(selectedDate, rows) },
                colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF4CAF50))
            ) {
                Text("Сохранить")
            }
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
                        .background(Color(0xFF2196F3))
                        .border(1.dp, Color.Black),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text("№", modifier = Modifier.weight(0.5f).border(1.dp, Color.Black).padding(8.dp), color = Color.White)
                    Text("Фамилия И.О.", modifier = Modifier.weight(2f).border(1.dp, Color.Black).padding(8.dp), color = Color.White)
                    Text("№ упр.", modifier = Modifier.weight(1.5f).border(1.dp, Color.Black).padding(8.dp), color = Color.White)
                    Text("Кол-во", modifier = Modifier.weight(1f).border(1.dp, Color.Black).padding(8.dp), color = Color.White)
                    Text("Всего", modifier = Modifier.weight(1f).border(1.dp, Color.Black).padding(8.dp), color = Color.White)
                    Text("В году", modifier = Modifier.weight(1f).border(1.dp, Color.Black).padding(8.dp), color = Color.White)
                    Text("К оплате", modifier = Modifier.weight(1f).border(1.dp, Color.Black).padding(8.dp), color = Color.White)
                    Text("", modifier = Modifier.weight(0.5f).border(1.dp, Color.Black).padding(8.dp), color = Color.White)
                }

                // Строки таблицы
                LazyColumn(state = lazyListState) {
                    itemsIndexed(rows) { index, row ->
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
                            onCountChange = { newCount ->
                                val totals = recalculateTotals(row.personId, newCount)
                                val updatedRow = row.copy(
                                    count = newCount,
                                    totalAll = totals.first,
                                    totalYear = totals.second,
                                    totalPay = totals.third
                                )
                                rows = rows.mapIndexed { i, r ->
                                    if (i == index) updatedRow else r
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Диалог добавления человека
    if (showAddPersonDialog) {
        AlertDialog(
            onDismissRequest = { showAddPersonDialog = false },
            title = { Text("Выберите сотрудника") },
            text = {
                Column {
                    persons.forEach { (id, name) ->
                        if (rows.none { it.personId == id }) {
                            TextButton(
                                onClick = {
                                    rows = rows + DayReportRow(
                                        tempId = nextTempId,
                                        personId = id,
                                        personName = name,
                                        exercise = "",
                                        count = 0,
                                        totalAll = "",
                                        totalYear = "",
                                        totalPay = ""
                                    )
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
    onCountChange: (Int) -> Unit
) {
    key(row.tempId) {
        var localExercise by remember { mutableStateOf(row.exercise) }
        var localCount by remember { mutableStateOf(row.count.toString()) }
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
                placeholder = { Text("8,12,26", fontSize = 10.sp) },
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
                    placeholder = { Text("4", fontSize = 10.sp) },
                    colors = TextFieldDefaults.outlinedTextFieldColors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
                if (isCountError) {
                    Text(text = "> 0", color = Color.Red, fontSize = 8.sp)
                }
            }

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
                IconButton(onClick = onMoveUp, modifier = Modifier.size(24.dp)) {
                    Text("▲", fontSize = 12.sp)
                }
                IconButton(onClick = onMoveDown, modifier = Modifier.size(24.dp)) {
                    Text("▼", fontSize = 12.sp)
                }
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