package com.fitatlas.app.ui

import com.fitatlas.app.data.Profile
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun formatDuration(seconds: Int): String = when {
    seconds < 60 -> "${seconds}s"
    seconds % 60 == 0 || seconds >= 600 -> "${(seconds + 30) / 60} min"
    else -> "${seconds / 60}m ${seconds % 60}s"
}

fun formatClock(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

/** Turns "Zone 2 · 60–70% HRmax" into "117–137 bpm" using the user's max heart rate. */
fun zoneToBpm(zone: String, profile: Profile): String? {
    val match = Regex("""(\d{2,3})\s*[–-]\s*(\d{2,3})\s*%""").find(zone) ?: return null
    val (lo, hi) = match.destructured
    return "${profile.bpm(lo.toInt())}–${profile.bpm(hi.toInt())} bpm"
}

fun dayLabel(timestamp: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    fun same(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    return when {
        same(cal, today) -> "Today"
        same(cal, yesterday) -> "Yesterday"
        else -> SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}

fun timeLabel(timestamp: Long): String = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))

fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

fun startOfWeekMillis(): Long = Calendar.getInstance().apply {
    add(Calendar.DAY_OF_YEAR, -6)
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis
