package org.sorokina.project

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.stack.Children
import org.sorokina.project.component.*
import org.sorokina.project.screen.*

@Composable
fun App(root: RootComponentImpl, updateSystemBars: (Boolean) -> Unit = {}) {
    val dark = root.useDarkTheme ?: isSystemInDarkTheme()
    val themeButton: @Composable () -> Unit = {
        IconButton(onClick = { root.setDarkTheme(!dark) }, enabled = !root.busy) {
            Icon(
                imageVector = if (dark) Icons.Default.LightMode else Icons.Default.DarkMode,
                contentDescription = if (dark) "Включить светлую тему" else "Включить тёмную тему"
            )
        }
    }
    SideEffect { updateSystemBars(dark) }
    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Surface(modifier = Modifier.fillMaxSize()) {
            val teacher = root.teacher
            when {
                !root.ready -> Column(
                    Modifier.safeDrawingPadding().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (root.busy) CircularProgressIndicator()
                    else {
                        Text(root.error.orEmpty())
                        Button(onClick = root::restoreSession) { Text("Повторить") }
                    }
                }
                teacher == null -> LoginScreen(root)
                else -> Children(root.childStack) { child ->
                    when (val page = child.configuration) {
                        Config.Home -> ScheduleScreen(root, teacher, week = false, themeButton = themeButton)
                        Config.Week -> ScheduleScreen(root, teacher, week = true, themeButton = themeButton)
                        is Config.Details -> {
                            val lesson = root.lessons.firstOrNull { it.id == page.lessonId }
                            if (lesson != null) {
                                DetailsScreen(child.instance as DetailsComponent, lesson, teacher, root::back)
                            } else {
                                LaunchedEffect(page) { root.back() }
                            }
                        }
                    }
                }
            }
        }
    }
}
