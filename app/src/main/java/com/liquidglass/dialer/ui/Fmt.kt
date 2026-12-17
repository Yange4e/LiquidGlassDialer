package com.liquidglass.dialer.ui

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Fmt {
    private val ru = Locale("ru")
    private val timeF = SimpleDateFormat("HH:mm", ru)
    private val dateF = SimpleDateFormat("d MMMM yyyy", ru)

    fun time(ms: Long): String = timeF.format(Date(ms))

    fun sameDay(a: Long, b: Long): Boolean {
        val ca = Calendar.getInstance().apply { timeInMillis = a }
        val cb = Calendar.getInstance().apply { timeInMillis = b }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
    }

    fun dayHeader(ms: Long): String {
        val now = System.currentTimeMillis()
        return when {
            sameDay(ms, now) -> "Сегодня"
            sameDay(ms, now - 86_400_000L) -> "Вчера"
            else -> dateF.format(Date(ms))
        }
    }

    fun duration(sec: Long): String {
        if (sec <= 0) return ""
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return when {
            h > 0 -> "$h ч $m мин"
            m > 0 -> "$m мин $s с"
            else -> "$s с"
        }
    }

    fun timer(ms: Long): String {
        val t = (ms / 1000).coerceAtLeast(0)
        val h = t / 3600
        val m = (t % 3600) / 60
        val s = t % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }
}
