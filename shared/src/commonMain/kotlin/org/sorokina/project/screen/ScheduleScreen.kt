package org.sorokina.project.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.sorokina.project.component.RootComponentImpl
import org.sorokina.project.model.*

@Composable
fun BackButton(back: () -> Unit) {
    IconButton(onClick = back) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(root: RootComponentImpl, teacher: Teacher, week: Boolean, themeButton: @Composable () -> Unit) {
    var current by remember { mutableStateOf(today()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30000)
            current = today()
        }
    }
    var selectedDay by rememberSaveable { mutableStateOf(1) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val day = if (week) selectedDay else current.number
    val groups = root.lessons.associate { it.groupId to it.group }.toList().sortedBy { it.first }
    val lessons = root.lessons.forDay(day, root.selectedGroups)

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (week) "Расписание по дням" else "Сегодня") },
            navigationIcon = { if (week) BackButton(root::back) },
            actions = {
                themeButton()
                if (!week) HomeMenu(root)
            }
        )
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                item {
                    if (week) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            shortDays.forEachIndexed { index, name ->
                                FilterChip(
                                    selected = day == index + 1,
                                    onClick = { selectedDay = index + 1 },
                                    label = { Text(name) }
                                )
                            }
                        }
                    } else {
                        Text(teacher.name, style = MaterialTheme.typography.titleMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val heading = if (week) dayNames[day - 1]
                            else dayNames[day - 1] + ", " + formatDate(current.utcMillis)
                        Text(heading, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FilledTonalButton(onClick = { showFilters = true }) { Text("Фильтры") }
                    }
                    if (root.selectedGroups.isNotEmpty()) {
                        Text(groups.filter { it.first in root.selectedGroups }.joinToString { it.second },
                            color = MaterialTheme.colorScheme.primary)
                    }
                    root.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
                if (lessons.isEmpty()) {
                    item {
                        Text(when {
                            root.selectedGroups.isNotEmpty() -> "У выбранных групп в этот день нет занятий"
                            week -> "В этот день занятий нет"
                            else -> "Сегодня занятий нет"
                        })
                    }
                }
                items(lessons, key = { it.id }) { lesson ->
                    Card(Modifier.fillMaxWidth().clickable { root.openLesson(lesson) }) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${lesson.number} пара", color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelLarge)
                                Text(lesson.time, style = MaterialTheme.typography.labelLarge)
                            }
                            Text(lesson.subject, style = MaterialTheme.typography.titleMedium)
                            Text("Группа ${lesson.group}", style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showFilters) {
        FilterDialog(groups, root.selectedGroups, onDismiss = { showFilters = false }) {
            root.selectedGroups = it
            showFilters = false
        }
    }
}

private val shortDays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

@Composable
private fun HomeMenu(root: RootComponentImpl) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "Меню")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Расписание по дням недели") }, onClick = {
                open = false
                root.openWeek()
            })
            DropdownMenuItem(text = { Text("Выйти") }, onClick = {
                open = false
                root.logout()
            })
        }
    }
}

@Composable
private fun FilterDialog(
    groups: List<Pair<Int, String>>,
    selected: Set<Int>,
    onDismiss: () -> Unit,
    onApply: (Set<Int>) -> Unit
) {
    var draft by remember { mutableStateOf(selected) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Фильтр по группам") },
        text = {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                groups.forEach { (id, name) ->
                    FilterChip(
                        selected = id in draft,
                        onClick = { draft = if (id in draft) draft - id else draft + id },
                        label = { Text(name) }
                    )
                }
            }
        },
        dismissButton = { TextButton(onClick = { onApply(emptySet()) }) { Text("Сбросить") } },
        confirmButton = { Button(onClick = { onApply(draft) }) { Text("Применить") } }
    )
}
