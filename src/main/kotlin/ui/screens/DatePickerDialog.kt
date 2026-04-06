package com.dar.daret_rev.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun DatePickerDialog(
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var currentYearMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.width(350.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Выберите дату", style = MaterialTheme.typography.h6)

                Spacer(Modifier.height(16.dp))

                // Навигация
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { currentYearMonth = currentYearMonth.minusMonths(1) }) {
                        Text("<")
                    }
                    Text(
                        currentYearMonth.format(DateTimeFormatter.ofPattern("LLLL yyyy")),
                        style = MaterialTheme.typography.subtitle1
                    )
                    TextButton(onClick = { currentYearMonth = currentYearMonth.plusMonths(1) }) {
                        Text(">")
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Дни недели
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { day ->
                        Text(day, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Календарь
                val firstDayOfMonth = currentYearMonth.atDay(1)
                val daysInMonth = currentYearMonth.lengthOfMonth()
                val firstDayOffset = (firstDayOfMonth.dayOfWeek.value + 5) % 7

                var dayCounter = 1
                for (week in 0..5) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        for (dayOfWeek in 0..6) {
                            val dayNumber = week * 7 + dayOfWeek
                            val isCurrentMonth = dayNumber >= firstDayOffset && dayCounter <= daysInMonth

                            if (isCurrentMonth) {
                                val date = currentYearMonth.atDay(dayCounter)
                                val isSelected = date == selectedDate

                                Button(
                                    onClick = { selectedDate = date },
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(2.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        backgroundColor = if (isSelected) MaterialTheme.colors.primary
                                        else MaterialTheme.colors.surface
                                    ),
                                    elevation = null,
                                    shape = RoundedCornerShape(4.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(
                                        text = dayCounter.toString(),
                                        color = if (isSelected) MaterialTheme.colors.onPrimary
                                        else MaterialTheme.colors.onSurface
                                    )
                                }
                                dayCounter++
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Кнопки диалога
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Отмена")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            selectedDate?.let { onDateSelected(it) }
                        },
                        enabled = selectedDate != null
                    ) {
                        Text("Выбрать")
                    }
                }
            }
        }
    }
}