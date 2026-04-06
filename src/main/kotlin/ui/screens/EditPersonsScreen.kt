package com.dar.daret_rev.ui.screens


import com.dar.daret_rev.models.PersonItem
import com.dar.daret_rev.models.Persons



import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import com.dar.daret_rev.models.SkydivingDay
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert


class EditPersonsScreen {
}

@Composable
fun EditPersonsScreen(
    onBack: () -> Unit,
    onEditEmployee: (Int) -> Unit,
    onDeleteEmployee: (Int) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var personToDelete by remember { mutableStateOf<PersonItem?>(null) }

    // тригер отрисовки экрана
    var updateTrigger by remember { mutableStateOf(0) }

    // данные вводимые в форму добавления
    var newPersonName by remember { mutableStateOf("") }
    var initialScore by remember { mutableStateOf("") }
    var initialYearScore by remember { mutableStateOf("") }

    // тригеры валидации полей
    var nameError by remember { mutableStateOf<String?>(null) }
    var scoreError by remember { mutableStateOf<String?>(null) }
    var yearScoreError by remember { mutableStateOf<String?>(null) }

    val validateName = { name: String ->
        val parts = name.trim().split(Regex("\\s+"))
        if (parts.size == 3) null else "Введите ПОЛНЫЕ фамилию, имя и отчество через ПРОБЕЛ"
    }

    val validateScore = { score: String ->
        val value = score.toIntOrNull()
        if (value != null && value >= 0) null else "Введите ЧИСЛО больше или равное 0"
    }

    val persons = remember(updateTrigger) {
        transaction {
            Persons.selectAll().map {
                PersonItem(
                    id = it[Persons.id],
                    name = it[Persons.name],
                    scoreOfSkydiving = it[Persons.scoreOfSkydiving],
                    scoreOfSkydivingYear = it[Persons.scoreOfSkydivingYear]
                )
            }
        }
    }

    val filteredPersons = persons.filter {
        it.name.contains(searchQuery, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Верхняя панель с кнопкой назад и заголовком
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(onClick = onBack) {
                Text("← Назад")
            }
            Text("Сотрудники", style = MaterialTheme.typography.h5)
            Button(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(4.dp))
                Text("Добавить")
            }
        }

        Spacer(Modifier.height(16.dp))

        // Поиск
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Поиск сотрудников...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true
        )

        Spacer(Modifier.height(16.dp))

        // проверка наличия сотрудников
        if (filteredPersons.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Нет зарегестрированных сотрудников")
            }
        } else {
            // список сотрудников
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredPersons) { person ->
                    PersonCard(
                        person = person,
                        onEdit = { onEditEmployee(person.id) },
                        onDelete = {
                            personToDelete = person
                            showDeleteDialog = true
                        }
                    )
                }
            }
        }

        // диалог добавления сотрудников
        if (showAddDialog) {
            AlertDialog(
                onDismissRequest = { showAddDialog = false },
                title = { Text("Добавить сотрудника") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newPersonName,
                            onValueChange = {
                                newPersonName = it
                                nameError = validateName(it)
                            },
                            placeholder = { Text("Фамилия Имя Отчество") },
                            isError = nameError != null,
                            singleLine = true
                        )
                        if (nameError != null) {
                            Text(
                                text = nameError!!,
                                color = MaterialTheme.colors.error,
                                style = MaterialTheme.typography.caption,
                                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                            )
                        }
                        OutlinedTextField(
                            value = initialScore,
                            onValueChange = {
                                initialScore = it
                                scoreError = validateScore(it)
                            },
                            placeholder = { Text("Начальное количество прыжков") },
                            isError = scoreError != null,
                            singleLine = true
                        )
                        if (scoreError != null) {
                            Text(
                                text = scoreError!!,
                                color = MaterialTheme.colors.error,
                                style = MaterialTheme.typography.caption,
                                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                            )
                        }
                        OutlinedTextField(
                            value = initialYearScore,
                            onValueChange = {
                                initialYearScore = it
                                yearScoreError = validateScore(it)
                                            },
                            placeholder = { Text("Прыжков за текущий год") },
                            singleLine = true
                        )
                        if (yearScoreError != null) {
                            Text(
                                text = yearScoreError!!,
                                color = MaterialTheme.colors.error,
                                style = MaterialTheme.typography.caption,
                                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val nameValid = validateName(newPersonName) == null
                            val scoreValid = validateScore(initialScore) == null

                            if (nameValid && scoreValid) {
                                transaction {
                                    Persons.insert {
                                        it[name] = newPersonName.trim()
                                        it[scoreOfSkydiving] = initialScore.toIntOrNull() ?: 0
                                        it[scoreOfSkydivingYear] = initialYearScore.toIntOrNull() ?: 0
                                    }
                                }
                                newPersonName = ""
                                initialScore = ""
                                initialYearScore = ""
                                nameError = null
                                scoreError = null
                                yearScoreError = null
                                showAddDialog = false
                                updateTrigger++
                            }
                        }
                    ) {
                        Text("Добавить")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddDialog = false }) {
                        Text("Отмена")
                    }
                }
            )
        }

        // диалог удаления сотрудников
        if (showDeleteDialog && personToDelete != null) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Подтверждение") },
                text = { Text("Удалить ${personToDelete?.name}?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            transaction {
                                Persons.deleteWhere { Persons.id eq (personToDelete?.id ?: 0) }
                            }
                            updateTrigger++
                            showDeleteDialog = false
                            personToDelete = null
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

@Composable
fun PersonCard(
    person: PersonItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        elevation = 2.dp,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(person.name, style = MaterialTheme.typography.body1)
                Text("Всего прыжков: ${person.scoreOfSkydiving}", style = MaterialTheme.typography.caption)
            }
            Row {
                TextButton(onClick = onEdit) {
                    Text("Изменить")
                }
                Button(onClick = onDelete) {
                    Icon(Icons.Default.Delete, null)
                }
            }
        }
    }
}