package org.sorokina.project.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal fun SQLiteConnection.initialize() {
    val version = prepare("PRAGMA user_version").use {
        it.step()
        it.getInt(0)
    }
    if (version >= 2) return
    execSQL("BEGIN TRANSACTION")
    try {
        if (version == 0) {
            createTables()
            fillSchedule()
        }
        prepareDemoNotes(updateExisting = version == 1)
        execSQL("PRAGMA user_version = 2")
        execSQL("COMMIT")
    } catch (e: Exception) {
        execSQL("ROLLBACK")
        throw e
    }
}

private fun SQLiteConnection.createTables() {
    execSQL("""CREATE TABLE teachers (
        id INTEGER PRIMARY KEY, name TEXT NOT NULL, login TEXT UNIQUE NOT NULL, password_hash TEXT NOT NULL)""")
    execSQL("CREATE TABLE groups (id INTEGER PRIMARY KEY, name TEXT UNIQUE NOT NULL)")
    execSQL("CREATE TABLE subjects (id INTEGER PRIMARY KEY, name TEXT UNIQUE NOT NULL)")
    execSQL("CREATE TABLE classrooms (id INTEGER PRIMARY KEY, building TEXT NOT NULL, room TEXT NOT NULL)")
    execSQL("""CREATE TABLE assessments (
        group_id INTEGER REFERENCES groups(id), subject_id INTEGER REFERENCES subjects(id),
        kind TEXT NOT NULL, date_time TEXT NOT NULL, PRIMARY KEY(group_id, subject_id))""")
    execSQL("""CREATE TABLE lessons (
        id INTEGER PRIMARY KEY, teacher_id INTEGER NOT NULL REFERENCES teachers(id),
        group_id INTEGER NOT NULL, subject_id INTEGER NOT NULL,
        room_id INTEGER NOT NULL REFERENCES classrooms(id),
        day INTEGER NOT NULL, number INTEGER NOT NULL, start_time TEXT NOT NULL, end_time TEXT NOT NULL,
        FOREIGN KEY(group_id, subject_id) REFERENCES assessments(group_id, subject_id),
        UNIQUE(teacher_id, day, number), UNIQUE(group_id, day, number), UNIQUE(room_id, day, number))""")
    execSQL("""CREATE TABLE notes (
        id INTEGER PRIMARY KEY, group_id INTEGER NOT NULL, subject_id INTEGER NOT NULL,
        note_date INTEGER NOT NULL, body TEXT NOT NULL,
        FOREIGN KEY(group_id, subject_id) REFERENCES assessments(group_id, subject_id))""")
}

private fun SQLiteConnection.fillSchedule() {
    execSQL("""INSERT INTO teachers VALUES
        (1, 'Соколов Андрей Викторович', 'teacher', '5170979c566985c50f192f8cceedac74c1fa4a97')""")
    execSQL("""INSERT INTO groups VALUES
        (1, 'ИВТ-231'), (2, 'ИВТ-232'), (3, 'ПИ-231'), (4, 'ПИ-232'), (5, 'ИС-231')""")
    execSQL("""INSERT INTO subjects VALUES
        (1, 'Базы данных'), (2, 'Программирование'), (3, 'Компьютерные сети')""")
    execSQL("INSERT INTO classrooms VALUES (1, '1', '305'), (2, '1', '412'), (3, '2', '218')")

    val times = listOf("09:00", "12:00", "15:00")
    for (group in 1..5) {
        for (subject in 1..3) {
            val kind = if (subject == 3) "Зачёт" else "Экзамен"
            val date = "${10 + group + (subject - 1) * 6}.01.2027"
            execSQL("INSERT INTO assessments VALUES ($group, $subject, '$kind', '$date ${times[subject - 1]}')")
        }
    }

    val starts = listOf("08:00", "09:45", "11:30", "13:45", "15:30", "17:15")
    val ends = listOf("09:30", "11:15", "13:00", "15:15", "17:00", "18:45")
    for (day in 1..6) {
        for (index in starts.indices) {
            val group = (day - 1 + index) % 5 + 1
            val subject = (day - 1 + index * 2) % 3 + 1
            val room = (index + 2 * day) % 3 + 1
            execSQL("""INSERT INTO lessons VALUES
                (NULL, 1, $group, $subject, $room, $day, ${index + 1}, '${starts[index]}', '${ends[index]}')""")
        }
    }
}

private val assignments = listOf(
    listOf("Построить схему базы данных библиотеки.",
        "Написать три запроса с объединением таблиц.",
        "Реализовать сортировку массива и проверить на примерах.",
        "Добавить обработку ошибок при чтении файла."),
    listOf("Определить таблицы и ключи для учёта заказов.",
        "Найти покупателей без заказов с помощью LEFT JOIN.",
        "Написать функцию двоичного поиска.",
        "Проверить поиск в пустом массиве и в массиве с повторами."),
    listOf("Спроектировать базу данных для записи на курсы.",
        "Составить запрос для подсчёта слушателей на каждом курсе.",
        "Реализовать подсчёт частоты слов в тексте.",
        "Вывести пять самых частых слов без учёта регистра."),
    listOf("Составить схему хранения маршрутов и остановок.",
        "Найти маршруты, проходящие через две заданные остановки.",
        "Написать программу для сложения двух матриц.",
        "Добавить проверку размерности матриц."),
    listOf("Описать связи между складами, товарами и поставками.",
        "Рассчитать остаток каждого товара на складе.",
        "Реализовать очередь заявок.",
        "Проверить добавление и извлечение элементов очереди.")
)

private fun SQLiteConnection.prepareDemoNotes(updateExisting: Boolean) {
    val dates = listOf(1796083200000L, 1796688000000L, 1796169600000L, 1796774400000L)
    val sql = if (updateExisting) {
        """UPDATE notes SET body = ? WHERE group_id = ? AND subject_id = ?
            AND note_date = ? AND id = ? AND body = ?"""
    } else {
        "INSERT INTO notes(body, group_id, subject_id, note_date) VALUES(?, ?, ?, ?)"
    }
    assignments.forEachIndexed { groupIndex, tasks ->
        tasks.forEachIndexed { index, text ->
            prepare(sql).use {
                it.bindText(1, text)
                it.bindInt(2, groupIndex + 1)
                it.bindInt(3, if (index < 2) 1 else 2)
                it.bindLong(4, dates[index])
                if (updateExisting) {
                    it.bindInt(5, groupIndex * 4 + index + 1)
                    it.bindText(6, assignments.first()[index])
                }
                it.step()
            }
        }
    }
}
