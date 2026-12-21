package org.sorokina.project.component

import androidx.compose.runtime.*
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.sorokina.project.data.ScheduleDatabase
import org.sorokina.project.model.Lesson
import org.sorokina.project.model.Note

class DetailsComponent(context: ComponentContext) : ComponentContext by context {
    private val scope = coroutineScope()
    var notes by mutableStateOf<List<Note>?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf(false)
        private set

    fun load(lesson: Lesson) = update(lesson) {}
    fun add(lesson: Lesson, date: Long, text: String, done: () -> Unit) =
        update(lesson, done) { it.addNote(lesson, date, text) }
    fun delete(lesson: Lesson, note: Note, done: () -> Unit) =
        update(lesson, done) { it.deleteNote(lesson, note.id) }

    private fun update(lesson: Lesson, done: () -> Unit = {}, change: (ScheduleDatabase) -> Unit) {
        if (busy) return
        busy = true
        error = false
        scope.launch {
            try {
                notes = withDatabase {
                    change(it)
                    it.notes(lesson)
                }
                done()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                error = true
            } finally {
                busy = false
            }
        }
    }
}
