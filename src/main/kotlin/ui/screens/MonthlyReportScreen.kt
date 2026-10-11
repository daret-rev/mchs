package com.dar.daret_rev.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dar.daret_rev.utils.MonthlyReportService
import java.awt.FileDialog
import java.awt.Frame
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun MonthlyReportScreen(onBack: () -> Unit) {
    var selectedMonth by remember { mutableStateOf(LocalDate.now().month) }
    var selectedYear by remember { mutableStateOf(LocalDate.now().year) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Формирование месячного рапорта", style = MaterialTheme.typography.h5)
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = {
                if (selectedMonth == Month.JANUARY) {
                    selectedMonth = Month.DECEMBER
                    selectedYear--
                } else {
                    selectedMonth = Month.of(selectedMonth.value - 1)
                }
            }) {
                Text("←")
            }
            Text(
                "${selectedMonth.getDisplayName(TextStyle.FULL_STANDALONE, Locale.forLanguageTag("ru"))} $selectedYear",
                modifier = Modifier.padding(horizontal = 24.dp),
                style = MaterialTheme.typography.h6
            )
            Button(onClick = {
                if (selectedMonth == Month.DECEMBER) {
                    selectedMonth = Month.JANUARY
                    selectedYear++
                } else {
                    selectedMonth = Month.of(selectedMonth.value + 1)
                }
            }) {
                Text("→")
            }
        }
        Spacer(Modifier.height(24.dp))
        Row {
            Button(onClick = onBack) {
                Text("Назад")
            }
            Spacer(Modifier.width(12.dp))
            Button(onClick = {
                val dialog = FileDialog(Frame(), "Сохранить месячный рапорт", FileDialog.SAVE)
                val monthName = selectedMonth.getDisplayName(
                    TextStyle.FULL_STANDALONE,
                    Locale.forLanguageTag("ru")
                )
                dialog.file = "Рапорт прыжки $monthName $selectedYear.docx"
                dialog.isVisible = true
                val directory = dialog.directory
                val fileName = dialog.file
                if (directory != null && fileName != null) {
                    try {
                        MonthlyReportService.generate(
                            selectedYear,
                            selectedMonth,
                            java.io.File(directory, fileName)
                        )
                        errorMessage = null
                    } catch (exception: Exception) {
                        errorMessage = exception.message ?: "Не удалось сформировать рапорт."
                    }
                }
            }) {
                Text("Сформировать Word")
            }
        }
    }

    errorMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { errorMessage = null },
            title = { Text("Не удалось сформировать рапорт") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { errorMessage = null }) {
                    Text("Закрыть")
                }
            }
        )
    }
}
