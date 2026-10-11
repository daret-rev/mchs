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
import org.jetbrains.exposed.sql.update
import java.time.LocalDate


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
    var newPosition by remember { mutableStateOf("") }
    var initialScore by remember { mutableStateOf("") }
    var addedDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var addedDateError by remember { mutableStateOf<String?>(null) }

    // тригеры валидации полей
    var nameError by remember { mutableStateOf<String?>(null) }
    var positionError by remember { mutableStateOf<String?>(null) }
    var scoreError by remember { mutableStateOf<String?>(null) }

    val validateName = { name: String ->
        val parts = name.trim().split(Regex("\\s+"))
        if (parts.size == 3) null else "Введите ПОЛНЫЕ фамилию, имя и отчество через ПРОБЕЛ"
    }

    val validatePosition = { position: String ->
        var flag = true
        for (c in position) {
            if (c.isDigit()) flag = false
        }
        if (flag) null else "Используйте только строковые символы"
    }

    val validateScore = { score: String ->
        val value = score.toIntOrNull()
        if (value != null && value >= 0) null else "Введите ЧИСЛО больше или равное 0"
    }

    // поля для диалога редактирования
    var showEditDialog by remember { mutableStateOf(false) }
    var personToEdit by remember { mutableStateOf<PersonItem?>(null) }
    var editName by remember { mutableStateOf("") }
    var editTotalScore by remember { mutableStateOf("") }
    var editYearScore by remember { mutableStateOf("") }
    var editNameError by remember { mutableStateOf<String?>(null) }
    var editTotalError by remember { mutableStateOf<String?>(null) }
    var editYearError by remember { mutableStateOf<String?>(null) }

    val persons = remember(updateTrigger) {
        transaction {
            Persons.selectAll().map {
                PersonItem(
                    id = it[Persons.id],
                    name = it[Persons.name],
                    position = it[Persons.position],
                    scoreOfSkydiving = it[Persons.scoreOfSkydiving],
                    scoreOfSkydivingYear = it[Persons.scoreOfSkydivingYear],
                    scoreOfSkydivingMonth = it[Persons.scoreOfSkydivingMonth],
                    addedDate = it[Persons.addedDate]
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
                        onEdit = {
                            personToEdit = person
                            editName = person.name
                            editTotalScore = person.scoreOfSkydiving.toString()
                            editYearScore = person.scoreOfSkydivingYear.toString()
                            showEditDialog = true
                        },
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
                            value = newPosition,
                            onValueChange = {
                                newPosition = it
                                positionError = validatePosition(it)
                            },
                            placeholder = { Text("Должность") },
                            isError = positionError != null,
                            singleLine = true
                        )
                        if (positionError != null) {
                            Text(
                                text = positionError!!,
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
                        OutlinedTextField(
                            value = addedDate,
                            onValueChange = {
                                addedDate = it
                                addedDateError = runCatching { LocalDate.parse(it) }
                                    .fold({ null }, { "Введите дату в формате ГГГГ-ММ-ДД" })
                            },
                            placeholder = { Text("Дата добавления (ГГГГ-ММ-ДД)") },
                            isError = addedDateError != null,
                            singleLine = true
                        )
                        addedDateError?.let {
                            Text(it, color = MaterialTheme.colors.error, style = MaterialTheme.typography.caption)
                        }
                        if (scoreError != null) {
                            Text(
                                text = scoreError!!,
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
                            val parsedAddedDate = runCatching { LocalDate.parse(addedDate) }.getOrNull()
                            if (parsedAddedDate == null) {
                                addedDateError = "Введите дату в формате ГГГГ-ММ-ДД"
                            }

                            if (nameValid && scoreValid && parsedAddedDate != null) {
                                transaction {
                                    Persons.insert {
                                        it[name] = newPersonName.trim()
                                        it[position] = newPosition.trim()
                                        it[scoreOfSkydiving] = initialScore.toIntOrNull() ?: 0
                                        it[scoreOfSkydivingYear] = 0
                                        it[scoreOfSkydivingMonth] = 0
                                        it[Persons.addedDate] = parsedAddedDate
                                    }
                                }
                                newPersonName = ""
                                newPosition = ""
                                initialScore = ""
                                addedDate = LocalDate.now().toString()
                                addedDateError = null
                                nameError = null
                                positionError = null
                                scoreError = null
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

        // диалог редактирования сотрудников
        if (showEditDialog && personToEdit != null) {
            AlertDialog(
                onDismissRequest = { showEditDialog = false },
                title = { Text("Редактировать сотрудника") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = {
                                editName = it
                                editNameError = validateName(it)
                            },
                            placeholder = { Text("Фамилия Имя Отчество") },
                            isError = editNameError != null,
                            singleLine = true
                        )
                        if (editNameError != null) {
                            Text(
                                text = editNameError!!,
                                color = MaterialTheme.colors.error,
                                style = MaterialTheme.typography.caption,
                                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                            )
                        }
                        OutlinedTextField(
                            value = editTotalScore,
                            onValueChange = {
                                editTotalScore = it
                                editTotalError = validateScore(it)
                            },
                            placeholder = { Text("Стартовое количество прыжков") },
                            isError = editTotalError != null,
                            singleLine = true
                        )
                        if (editTotalError != null) {
                            Text(
                                text = editTotalError!!,
                                color = MaterialTheme.colors.error,
                                style = MaterialTheme.typography.caption,
                                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                            )
                        }
                        OutlinedTextField(
                            value = editYearScore,
                            onValueChange = {
                                editYearScore = it
                                editYearError = validateScore(it)
                            },
                            placeholder = { Text("Прыжков за текущий год") },
                            isError = editYearError != null,
                            singleLine = true
                        )
                        if (editYearError != null) {
                            Text(
                                text = editYearError!!,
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
                            val nameValid = validateName(editName) == null
                            val totalValid = validateScore(editTotalScore) == null
                            val yearValid = validateScore(editYearScore) == null

                            if (nameValid && totalValid && yearValid) {
                                transaction {
                                    Persons.update({ Persons.id eq personToEdit!!.id }) {
                                        it[Persons.name] = editName.trim()
                                        it[Persons.scoreOfSkydiving] = editTotalScore.toIntOrNull() ?: 0
                                        it[Persons.scoreOfSkydivingYear] = editYearScore.toIntOrNull() ?: 0
                                    }
                                }
                                updateTrigger++
                                showEditDialog = false
                                personToEdit = null
                            }
                        }
                    ) {
                        Text("Сохранить")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditDialog = false }) {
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
                Text("Стартовое количество прыжков: ${person.scoreOfSkydiving}", style = MaterialTheme.typography.caption)
                Text("Добавлен: ${person.addedDate}", style = MaterialTheme.typography.caption)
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