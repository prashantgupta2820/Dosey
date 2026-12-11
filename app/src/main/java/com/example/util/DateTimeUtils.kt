package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateTimeUtils {

    fun todayEpochDay(): Long = millisToEpochDay(System.currentTimeMillis())

    fun millisToEpochDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Compute local calendar day index robustly across DST using UTC noon offset
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
        }
        return utcCal.timeInMillis / 86_400_000L
    }

    fun epochDayToCalendar(epochDay: Long): Calendar {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * 86_400_000L + 43_200_000L
        }
        return Calendar.getInstance().apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun epochDayToMillis(epochDay: Long, minutesFromMidnight: Int = 0): Long {
        val cal = epochDayToCalendar(epochDay)
        cal.set(Calendar.HOUR_OF_DAY, minutesFromMidnight / 60)
        cal.set(Calendar.MINUTE, minutesFromMidnight % 60)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun formatEpochDay(epochDay: Long): String {
        val cal = epochDayToCalendar(epochDay)
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return sdf.format(cal.time)
    }

    fun formatShortDay(epochDay: Long): String {
        val cal = epochDayToCalendar(epochDay)
        val sdf = SimpleDateFormat("EEE\nd", Locale.getDefault())
        return sdf.format(cal.time)
    }

    fun formatDayHeader(epochDay: Long): String {
        val today = todayEpochDay()
        return when (epochDay) {
            today -> "Today • ${formatEpochDay(epochDay)}"
            today + 1 -> "Tomorrow • ${formatEpochDay(epochDay)}"
            today - 1 -> "Yesterday • ${formatEpochDay(epochDay)}"
            else -> {
                val cal = epochDayToCalendar(epochDay)
                SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(cal.time)
            }
        }
    }

    fun formatTime12h(minutesFromMidnight: Int): String {
        val hour24 = (minutesFromMidnight / 60).coerceIn(0, 23)
        val minute = (minutesFromMidnight % 60).coerceIn(0, 59)
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.getDefault(), "%d:%02d %s", hour12, minute, amPm)
    }

    fun formatTime24h(minutesFromMidnight: Int): String {
        val hour24 = (minutesFromMidnight / 60).coerceIn(0, 23)
        val minute = (minutesFromMidnight % 60).coerceIn(0, 59)
        return String.format(Locale.getDefault(), "%02d:%02d", hour24, minute)
    }

    fun parseTimeMinutes(hhMm: String): Int {
        val parts = hhMm.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return h * 60 + m
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatTimeFromMillis(millis: Long): String {
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }
}
