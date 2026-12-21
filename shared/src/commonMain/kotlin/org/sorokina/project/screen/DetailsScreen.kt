package org.sorokina.project.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.sorokina.project.component.DetailsComponent
import org.sorokina.project.model.*
import vgtuschedule.shared.generated.resources.Res
import vgtuschedule.shared.generated.resources.delete

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(component: DetailsComponent, lesson: Lesson, teacher: Teacher, back: () -> Unit) {
    var creating by rememberSaveable { mutableStateOf(false) }
    var removingId by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(lesson.id) { component.load(lesson) }
    val notes = component.notes
    Scaffold(topBar = {
        TopAppBar(title = { Text("Занятие") }, navigationIcon = { BackButton(back) })
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                item {
                    Text(lesson.subject, style = MaterialTheme.typography.headlineSmall)
                    Text("Группа ${lesson.group}", color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleMedium)
                    Text(teacher.name)
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text("${dayNames[lesson.day - 1]}, ${lesson.number} пара · ${lesson.time}")
                    Text("Корпус ${lesson.building}, аудитория ${lesson.room}")
                    Text("${lesson.assessment} · ${lesson.assessmentTime}")
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Заметки", style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(vertical = 8.dp))
                        Button(onClick = { creating = true }, enabled = !component.busy && notes != null) {
                            Text("Добавить заметку")
                        }
                    }
                    when {
                        component.error -> {
                            Text("Ошибка работы с заметками", color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = { component.load(lesson) }) { Text("Повторить") }
                        }
                        notes == null -> CircularProgressIndicator()
                        notes.isEmpty() -> Text("Заметок пока нет", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(notes.orEmpty(), key = { it.id }) { note ->
                    ListItem(
                        supportingContent = { Text(note.text, style = MaterialTheme.typography.bodyLarge) },
                        trailingContent = {
                            IconButton(onClick = { removingId = note.id }, enabled = !component.busy) {
                                Icon(painterResource(Res.drawable.delete), contentDescription = "Удалить заметку")
                            }
                        }
                    ) { Text(formatDate(note.date), color = MaterialTheme.colorScheme.primary) }
                    HorizontalDivider()
                }
            }
        }
    }

    if (creating) {
        NoteDialog(component, lesson, onDismiss = { creating = false }) { date, text ->
            component.add(lesson, date, text) { creating = false }
        }
    }
    notes?.firstOrNull { it.id == removingId }?.let { note ->
        AlertDialog(
            onDismissRequest = { removingId = null },
            title = { Text("Удалить заметку?") },
            text = { Text(if (component.error) "Не удалось удалить заметку" else note.text, maxLines = 5) },
            dismissButton = { TextButton(onClick = { removingId = null }) { Text("Отмена") } },
            confirmButton = {
                TextButton(enabled = !component.busy, onClick = {
                    component.delete(lesson, note) { removingId = null }
                }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteDialog(
    component: DetailsComponent,
    lesson: Lesson,
    onDismiss: () -> Unit,
    save: (Long, String) -> Unit
) {
    var date by rememberSaveable { mutableStateOf(today().utcMillis) }
    var text by rememberSaveable { mutableStateOf("") }
    var calendarOpen by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новая заметка") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Text("${lesson.group} · ${lesson.subject}", style = MaterialTheme.typography.titleSmall)
                FilledTonalButton(onClick = { calendarOpen = true }) { Text("Дата · ${formatDate(date)}") }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Текст заметки") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        hintLocales = LocaleList("ru-RU,en-US")
                    ),
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                if (component.error) Text("Не удалось сохранить заметку", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        confirmButton = {
            Button(onClick = { save(date, text) }, enabled = text.isNotBlank() && !component.busy) {
                Text("Сохранить")
            }
        }
    )
    if (calendarOpen) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = date)
        DatePickerDialog(
            onDismissRequest = { calendarOpen = false },
            confirmButton = {
                TextButton(onClick = {
                    date = picker.selectedDateMillis ?: date
                    calendarOpen = false
                }, enabled = picker.selectedDateMillis != null) { Text("Выбрать") }
            },
            dismissButton = { TextButton(onClick = { calendarOpen = false }) { Text("Отмена") } }
        ) {
            DatePicker(picker, title = null, headline = null, showModeToggle = false)
        }
    }
}
