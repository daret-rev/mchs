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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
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
    onOpenReport: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    var updateTrigger by remember { mutableStateOf(0) }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var reportToDelete by remember { mutableStateOf<ReportItem?>(null) }

    val reports = remember(updateTrigger) {
        transaction {
            SkydivingDay.selectAll()
                .groupBy { it[SkydivingDay.date] }
                .keys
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

    Row(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Column(
            modifier = Modifier.width(250.dp).padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onEditPersons,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Person, null)
                Spacer(Modifier.width(8.dp))
                Text("Редактировать сотрудников")
            }

            Button(
                onClick = onNewDayReport,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.DateRange, null)
                Spacer(Modifier.width(8.dp))
                Text("Отчёт за день")
            }

            Button(
                onClick = onNewMonthReport,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Создать новый отчёт")
            }
        }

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
                                Icon(Icons.Default.Delete, null, tint = Color.Red)
                            }

                            if (showDeleteDialog && reportToDelete != null) {
                                AlertDialog(
                                    onDismissRequest = { showDeleteDialog = false },
                                    title = { Text("Подтверждение") },
                                    text = { Text("Удалить отчёт ${reportToDelete?.name}?") },
                                    confirmButton = {
                                        TextButton(
                                            onClick = {
                                                val reportDate = LocalDate.parse(reportToDelete!!.name, DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                                                transaction {
                                                    SkydivingDay.deleteWhere { SkydivingDay.date eq reportDate }
                                                }
                                                updateTrigger++
                                                showDeleteDialog = false
                                                reportToDelete = null
                                            }
                                        ) {
                                            Text("Удалить")
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showDeleteDialog = false }) {
                                            Text("Отмена")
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
}