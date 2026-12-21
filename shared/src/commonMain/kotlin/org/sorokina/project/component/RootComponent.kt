package org.sorokina.project.component

import androidx.compose.runtime.*
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.*
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import okio.FileSystem
import okio.Path.Companion.toPath
import org.sorokina.project.data.ScheduleDatabase
import org.sorokina.project.model.*
import org.sorokina.project.preferences.*

@Serializable
sealed interface Config {
    @Serializable data object Home : Config
    @Serializable data object Week : Config
    @Serializable data class Details(val lessonId: Int) : Config
}

private val preferences by lazy { createDataStore() }

internal suspend fun <T> withDatabase(action: (ScheduleDatabase) -> T): T =
    withContext(Dispatchers.IO) {
        val directory = appDatabasesDirPath().toPath()
        FileSystem.SYSTEM.createDirectories(directory)
        ScheduleDatabase((directory / "schedule.db").toString()).use(action)
    }

class RootComponentImpl(componentContext: ComponentContext) : ComponentContext by componentContext {
    private val scope = coroutineScope()
    private val navigation = StackNavigation<Config>()
    val childStack = childStack(
        source = navigation,
        serializer = Config.serializer(),
        initialConfiguration = Config.Home,
        handleBackButton = true,
        childFactory = { config, context ->
            if (config is Config.Details) DetailsComponent(context) else context
        }
    )

    var useDarkTheme by mutableStateOf<Boolean?>(null)
        private set
    var teacher by mutableStateOf<Teacher?>(null)
        private set
    var lessons by mutableStateOf(emptyList<Lesson>())
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var ready by mutableStateOf(false)
        private set

    private val groupSerializer = SetSerializer(Int.serializer())
    var selectedGroups by mutableStateOf(stateKeeper.consume("groups", groupSerializer) ?: emptySet())

    init {
        stateKeeper.register("groups", groupSerializer) { selectedGroups }
        restoreSession()
    }

    private fun runTask(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                error = "Не удалось открыть или сохранить данные. Повторите попытку."
            } finally {
                busy = false
            }
        }
    }

    fun restoreSession() = runTask {
        val savedPreferences = preferences.data.first()
        useDarkTheme = savedPreferences.useDarkTheme
        val id = savedPreferences.teacherId
        val (user, schedule) = withDatabase { db ->
            val saved = id?.let { db.teacher(it) }
            saved to (saved?.let { db.lessons(it.id) } ?: emptyList())
        }
        if (user == null) {
            navigation.popToFirst()
            selectedGroups = emptySet()
        }
        teacher = user
        lessons = schedule
        ready = true
    }

    fun login(login: String, password: String) = runTask {
        val result = withDatabase { db ->
            db.login(login, password)?.let { it to db.lessons(it.id) }
        }
        if (result == null) {
            error = "Неверный логин или пароль"
        } else {
            preferences.updateData { it.copy(teacherId = result.first.id) }
            teacher = result.first
            lessons = result.second
        }
    }

    fun setDarkTheme(dark: Boolean) = runTask {
        preferences.updateData { it.copy(useDarkTheme = dark) }
        useDarkTheme = dark
    }

    fun logout() = runTask {
        preferences.updateData { it.copy(teacherId = null) }
        selectedGroups = emptySet()
        navigation.popToFirst()
        lessons = emptyList()
        teacher = null
    }

    fun openWeek() = navigation.pushNew(Config.Week)
    fun openLesson(lesson: Lesson) = navigation.pushNew(Config.Details(lesson.id))
    fun back() { navigation.pop() }
}
