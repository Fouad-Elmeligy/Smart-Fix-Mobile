package com.fcitu.smartfix.ui.utils

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
fun LocalDateTime.Companion.now(timeZone: TimeZone = TimeZone.currentSystemDefault()): LocalDateTime {
    return Clock.System.now().toLocalDateTime(timeZone)
}

fun LocalDateTime.formatAsTime(am: String = "AM", pm: String = "PM"): String {
    val timeFormat = LocalDateTime.Format {
        amPmHour()
        char(':')
        minute()
        char(' ')
        amPmMarker(am, pm)
    }
    return this.format(timeFormat)
}

// Timestamp (epoch millis) overload — Order.OrderTimeline stores Long values.
fun Long?.formatAsTime(): String {
    if (this == null || this == 0L) return "--:--"
    val calendar = java.util.Calendar.getInstance()
    calendar.timeInMillis = this
    val hour = calendar.get(java.util.Calendar.HOUR).let { if (it == 0) 12 else it }
    val minute = calendar.get(java.util.Calendar.MINUTE)
    val amPm = if (calendar.get(java.util.Calendar.AM_PM) == java.util.Calendar.AM) "AM" else "PM"
    return String.format("%02d:%02d %s", hour, minute, amPm)
}

// Epoch-millis date for Order.OrderTimeline timestamps (e.g. "25-12-2026").
fun Long?.formatAsDate(pattern: String = "dd-MM-yyyy"): String {
    if (this == null || this == 0L) return "--"
    val calendar = java.util.Calendar.getInstance()
    calendar.timeInMillis = this
    val day = calendar.get(java.util.Calendar.DAY_OF_MONTH)
    val month = calendar.get(java.util.Calendar.MONTH) + 1
    val year = calendar.get(java.util.Calendar.YEAR)
    return pattern
        .replace("dd", day.toString().padStart(2, '0'))
        .replace("MM", month.toString().padStart(2, '0'))
        .replace("yyyy", year.toString())
}

fun LocalDateTime.format(pattern: String = "dd-MM-yyyy"): String {
    return pattern
        .replace("dd", day.toString().padStart(2, '0'))
        .replace("MM", month.ordinal.plus(1).toString().padStart(2, '0'))
        .replace("yyyy", year.toString())
}