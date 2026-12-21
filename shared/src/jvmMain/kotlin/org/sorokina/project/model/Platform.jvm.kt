package org.sorokina.project.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

actual fun today(): Day {
    val local = Calendar.getInstance()
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    utc.clear()
    utc.set(local[Calendar.YEAR], local[Calendar.MONTH], local[Calendar.DAY_OF_MONTH])
    val number = (local[Calendar.DAY_OF_WEEK] + 5) % 7 + 1
    return Day(number, utc.timeInMillis)
}

actual fun formatDate(utcMillis: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.ROOT).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(java.util.Date(utcMillis))

actual fun passwordHash(password: String): String {
    val salt = "VGTU.demo.k7U2Zb".toByteArray()
    val spec = PBEKeySpec(password.toCharArray(), salt, 200000, 160)
    return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded.toHexString()
}
