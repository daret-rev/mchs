package com.dar.daret_rev.ui.screens


import com.dar.daret_rev.models.PersonItem
import com.dar.daret_rev.models.Persons



import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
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
    var editPosition by remember { mutableStateOf("") }
    var editNameError by remember { mutableStateOf<String?>(null) }
    var editPositionError by remember { mutableStateOf<String?>(null) }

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
                            editPosition = person.position
                            editNameError = null
                            editPositionError = null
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
                title = {
                    Text(
                        "Добавить сотрудника",
                        style = MaterialTheme.typography.h6,
                        maxLines = 2
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("ФИО")
                        OutlinedTextField(
                            value = newPersonName,
                            onValueChange = {
                                newPersonName = it
                                nameError = validateName(it)
                            },
                            modifier = Modifier.fillMaxWidth(),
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
                        Text("Должность")
                        OutlinedTextField(
                            value = newPosition,
                            onValueChange = {
                                newPosition = it
                                positionError = validatePosition(it)
                            },
                            modifier = Modifier.fillMaxWidth(),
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
                        Text("Начальное количество прыжков")
                        OutlinedTextField(
                            value = initialScore,
                            onValueChange = {
                                initialScore = it
                                scoreError = validateScore(it)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            isError = scoreError != null,
                            singleLine = true
                        )
                        Text("Дата добавления (ГГГГ-ММ-ДД)")
                        OutlinedTextField(
                            value = addedDate,
                            onValueChange = {
                                addedDate = it
                                addedDateError = runCatching { LocalDate.parse(it) }
                                    .fold({ null }, { "Введите дату в формате ГГГГ-ММ-ДД" })
                            },
                            modifier = Modifier.fillMaxWidth(),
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
                title = {
                    Text(
                        "Редактировать сотрудника",
                        style = MaterialTheme.typography.h6,
                        maxLines = 2
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("ФИО")
                        OutlinedTextField(
                            value = editName,
                            onValueChange = {
                                editName = it
                                editNameError = validateName(it)
                            },
                            modifier = Modifier.fillMaxWidth(),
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
                        Text("Должность")
                        OutlinedTextField(
                            value = editPosition,
                            onValueChange = {
                                editPosition = it
                                editPositionError = validatePosition(it)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            isError = editPositionError != null,
                            singleLine = true
                        )
                        if (editPositionError != null) {
                            Text(
                                text = editPositionError!!,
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
                            val positionValid = validatePosition(editPosition) == null

                            if (nameValid && positionValid) {
                                transaction {
                                    Persons.update({ Persons.id eq personToEdit!!.id }) {
                                        it[Persons.name] = editName.trim()
                                        it[Persons.position] = editPosition.trim()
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
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colors.surface
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
//                    Text(
//                        "СОТРУДНИК",
//                        style = MaterialTheme.typography.overline,
//                        color = MaterialTheme.colors.primary,
//                        maxLines = 1,
//                        softWrap = false,
//                        overflow = TextOverflow.Ellipsis
//                    )
                    Text(
                        person.name,
                        style = MaterialTheme.typography.h6,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (person.position.isNotBlank()) {
                        Text(
                            person.position,
                            style = MaterialTheme.typography.subtitle1,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column {
                    TextButton(onClick = onEdit) {
                        Text(
                            "Изменить",
                            style = MaterialTheme.typography.button,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(
                        onClick = onDelete,
                        colors = ButtonDefaults.buttonColors(backgroundColor = MaterialTheme.colors.secondary),
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Delete, null)
                    }
                }
            }
            Divider()
            Surface(
                color = MaterialTheme.colors.background,
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "СТАРТОВЫЕ ПРЫЖКИ",
                            style = MaterialTheme.typography.overline,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            person.scoreOfSkydiving.toString(),
                            style = MaterialTheme.typography.subtitle1,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "ДАТА ДОБАВЛЕНИЯ",
                            style = MaterialTheme.typography.overline,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            person.addedDate.toString(),
                            style = MaterialTheme.typography.subtitle1,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}