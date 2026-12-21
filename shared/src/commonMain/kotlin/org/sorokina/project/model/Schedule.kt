package org.sorokina.project.model

val dayNames = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")

data class Day(val number: Int, val utcMillis: Long)

expect fun today(): Day
expect fun formatDate(utcMillis: Long): String
expect fun passwordHash(password: String): String

data class Teacher(val id: Int, val name: String)

data class Lesson(
    val id: Int,
    val day: Int,
    val number: Int,
    val time: String,
    val groupId: Int,
    val group: String,
    val subjectId: Int,
    val subject: String,
    val building: String,
    val room: String,
    val assessment: String,
    val assessmentTime: String
)

data class Note(val id: Int, val date: Long, val text: String)

fun List<Lesson>.forDay(day: Int, groups: Set<Int>) =
    filter { it.day == day && (groups.isEmpty() || it.groupId in groups) }
