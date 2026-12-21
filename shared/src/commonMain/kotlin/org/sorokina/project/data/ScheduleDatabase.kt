package org.sorokina.project.data

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import org.sorokina.project.model.*

class ScheduleDatabase(path: String) : AutoCloseable {
    private val db = BundledSQLiteDriver().open(path)

    init {
        try {
            db.execSQL("PRAGMA foreign_keys = ON")
            db.initialize()
        } catch (e: Exception) {
            db.close()
            throw e
        }
    }

    override fun close() = db.close()

    fun login(login: String, password: String): Teacher? {
        db.prepare("SELECT id, name FROM teachers WHERE login = ? AND password_hash = ?").use {
            it.bindText(1, login.trim())
            it.bindText(2, passwordHash(password))
            return if (it.step()) Teacher(it.getInt(0), it.getText(1)) else null
        }
    }

    fun teacher(id: Int): Teacher? {
        db.prepare("SELECT name FROM teachers WHERE id = ?").use {
            it.bindInt(1, id)
            return if (it.step()) Teacher(id, it.getText(0)) else null
        }
    }

    fun lessons(teacherId: Int): List<Lesson> {
        val result = mutableListOf<Lesson>()
        val sql = """
            SELECT l.id, l.day, l.number, l.start_time, l.end_time,
                   g.id, g.name, s.id, s.name, c.building, c.room, a.kind, a.date_time
            FROM lessons l
            JOIN groups g ON g.id = l.group_id
            JOIN subjects s ON s.id = l.subject_id
            JOIN classrooms c ON c.id = l.room_id
            JOIN assessments a ON a.group_id = g.id AND a.subject_id = s.id
            WHERE l.teacher_id = ?
            ORDER BY l.day, l.number
        """
        db.prepare(sql).use { row ->
            row.bindInt(1, teacherId)
            while (row.step()) {
                result.add(Lesson(
                    id = row.getInt(0), day = row.getInt(1), number = row.getInt(2),
                    time = row.getText(3) + " – " + row.getText(4),
                    groupId = row.getInt(5), group = row.getText(6),
                    subjectId = row.getInt(7), subject = row.getText(8),
                    building = row.getText(9), room = row.getText(10),
                    assessment = row.getText(11), assessmentTime = row.getText(12)
                ))
            }
        }
        return result
    }

    fun notes(lesson: Lesson): List<Note> {
        val result = mutableListOf<Note>()
        val sql = """SELECT id, note_date, body FROM notes
            WHERE group_id = ? AND subject_id = ? ORDER BY note_date DESC, id DESC"""
        db.prepare(sql).use {
            it.bindInt(1, lesson.groupId)
            it.bindInt(2, lesson.subjectId)
            while (it.step()) {
                result.add(Note(it.getInt(0), it.getLong(1), it.getText(2)))
            }
        }
        return result
    }

    fun addNote(lesson: Lesson, date: Long, text: String) {
        require(text.isNotBlank())
        db.prepare("INSERT INTO notes(group_id, subject_id, note_date, body) VALUES(?, ?, ?, ?)").use {
            it.bindInt(1, lesson.groupId)
            it.bindInt(2, lesson.subjectId)
            it.bindLong(3, date)
            it.bindText(4, text.trim())
            it.step()
        }
    }

    fun deleteNote(lesson: Lesson, id: Int) {
        db.prepare("DELETE FROM notes WHERE id = ? AND group_id = ? AND subject_id = ?").use {
            it.bindInt(1, id)
            it.bindInt(2, lesson.groupId)
            it.bindInt(3, lesson.subjectId)
            it.step()
        }
    }
}
