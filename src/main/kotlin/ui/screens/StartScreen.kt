package com.dar.daret_rev.ui.screens


import androidx.compose.foundation.clickable
import com.dar.daret_rev.models.SkydivingDay


import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dar.daret_rev.utils.ExportService
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import java.awt.FileDialog
import java.awt.Frame
import java.time.LocalDate
import java.time.format.DateTimeFormatter

//@OptIn(ExperimentalMaterialApi::class)

data class ReportItem(
    val id: Int,
    val name: String
)

@Composable
fun StartScreen(
    onNewMonthReport: () -> Unit,
    onNewDayReport: () -> Unit,
    onEditPersons: () -> Unit,
    onOpenHelp: () -> Unit,
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    onOpenReport: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    // тригер обновления отрисовки
    var updateTrigger by remember { mutableStateOf(0) }

    // диалог удаления
    var showDeleteDialog by remember { mutableStateOf(false) }
    var reportToDelete by remember { mutableStateOf<ReportItem?>(null) }

    // меню файлов
    var showFileMenu by remember { mutableStateOf(false) }
    var showStatisticsMessage by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val reports = remember(updateTrigger) {
        transaction {
            SkydivingDay.selectAll()
                .map { it[SkydivingDay.date] }
                .distinct()
                .sortedByDescending { it }  // сначала новые
                .map { date ->
                    ReportItem(
                        id = date.hashCode(),
                        name = date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                    )
                }
        }
    }

    val filteredReports = reports.filter {
        it.name.contains(searchQuery, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Верхнее меню (Файл, Статистика)
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            Button(
                onClick = { showFileMenu = true },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Файл")
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = { showStatisticsMessage = true },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Статистика")
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = { showSettingsDialog = true },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Settings, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Настройки")
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onOpenHelp,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Помощь")
            }
        }

        // Основной контент
        Row(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            // Большие кнопки
            Column(
                modifier = Modifier.width(250.dp).padding(end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onEditPersons,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Default.Person, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Сотрудники")
                }

                Button(
                    onClick = onNewDayReport,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Default.DateRange, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Отчёт за день")
                }

                Button(
                    onClick = onNewMonthReport,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Месячный рапорт")
                }
            }

            // Список отчётов (поиск + карточки)
            Column(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Поиск...") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true
                )

                Spacer(Modifier.height(16.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredReports) { report ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenReport(report.name) },
                            elevation = 2.dp,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    report.name,
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.body1
                                )
                                IconButton(
                                    onClick = {
                                        reportToDelete = report
                                        showDeleteDialog = true
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colors.secondary)
                                }
                            }

                        }
                    }
                }
            }
        }

        if (showStatisticsMessage) {
            AlertDialog(
                onDismissRequest = { showStatisticsMessage = false },
                title = { Text("Статистика") },
                text = { Text("Данная функция пока не реализована") },
                confirmButton = {
                    TextButton(onClick = { showStatisticsMessage = false }) {
                        Text("Понятно")
                    }
                }
            )
        }

        if (showSettingsDialog) {
            val fontScaleOptions = listOf(1f, 1.15f, 1.3f, 1.5f)
            AlertDialog(
                onDismissRequest = { showSettingsDialog = false },
                title = { Text("Настройки отображения") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Размер шрифта")
                        fontScaleOptions.forEach { scale ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onFontScaleChange(scale) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = fontScale == scale,
                                    onClick = { onFontScaleChange(scale) }
                                )
                                Text(
                                    when (scale) {
                                        1f -> "Стандартный"
                                        1.15f -> "Крупный"
                                        1.3f -> "Очень крупный"
                                        else -> "Максимальный"
                                    },
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSettingsDialog = false }) {
                        Text("Готово")
                    }
                }
            )
        }

        if (showFileMenu) {
            AlertDialog(
                onDismissRequest = { showFileMenu = false },
                title = { Text("Файл") },
                text = {
                    Column {
                        TextButton(
                            onClick = {
                                val dialog = FileDialog(Frame(), "Сохранить архив", FileDialog.SAVE)
                                dialog.file = "export.mchs"
                                dialog.isVisible = true
                                if (dialog.file != null) {
                                    val path = dialog.directory
                                    val name = dialog.file
                                    val success = ExportService.export("ALL", path, name)
                                    if (success) {
                                        println("Экспорт успешен")
                                    } else {
                                        println("Ошибка экспорта")
                                    }
                                }
                                showFileMenu = false
                            }
                        ) {
                            Text("Экспорт всех данных (.mchs)")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showFileMenu = false }) {
                        Text("Отмена")
                    }
                }
            )
        }
    }
}