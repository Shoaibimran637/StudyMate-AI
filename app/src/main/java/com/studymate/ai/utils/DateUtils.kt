package com.studymate.ai.utils

import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Small date helpers. Dates are formatted with the user's locale, while the
 * "today/overdue" comparisons use local calendar days.
 */
object DateUtils {

    fun todayEpochDay(): Long {
        val calendar = Calendar.getInstance()
        return calendar.toEpochDay()
    }

    /** Formats a due date as "Mon, 4 Nov" (locale-aware). */
    fun formatDueDate(epochMillis: Long): String {
        val formatter = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
        return formatter.format(Date(epochMillis))
    }

    /** Formats a note timestamp as "4 Nov, 14:05". */
    fun formatTimestamp(epochMillis: Long): String {
        val formatter = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault())
        return formatter.format(Date(epochMillis))
    }

    fun isToday(epochMillis: Long): Boolean = toEpochDay(epochMillis) == todayEpochDay()

    fun isTomorrow(epochMillis: Long): Boolean = toEpochDay(epochMillis) == todayEpochDay() + 1

    fun isOverdue(epochMillis: Long): Boolean = dueDay(epochMillis) < todayEpochDay()

    /** For tasks, the due day is the day it is due (not the exact time). */
    fun dueDay(epochMillis: Long): Long = toEpochDay(epochMillis)

    /** Start of the local day for a due timestamp. */
    fun startOfDay(epochMillis: Long): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    fun toEpochDay(epochMillis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = epochMillis
    }.toEpochDay()

    /** Number of calendar days from today until [epochMillis] (negative = past). */
    fun daysFromToday(epochMillis: Long): Long = dueDay(epochMillis) - todayEpochDay()

    /**
     * Material DatePicker works in UTC midnights. Convert local midnight to the
     * same UTC instant for display in the picker.
     */
    fun toDatePickerMillis(localMillis: Long): Long {
        val date = Instant.ofEpochMilli(localMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    /** Converts the DatePicker's UTC midnight back to local midnight. */
    fun fromDatePickerMillis(utcMillis: Long): Long {
        val date = Instant.ofEpochMilli(utcMillis)
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
        return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun Calendar.toEpochDay(): Long {
        val year = get(Calendar.YEAR)
        val month = get(Calendar.MONTH) + 1
        val day = get(Calendar.DAY_OF_MONTH)
        return java.time.LocalDate.of(year, month, day).toEpochDay()
    }
}
