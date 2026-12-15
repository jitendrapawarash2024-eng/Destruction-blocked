package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Calendar

@Entity(tableName = "work_schedules")
data class WorkSchedule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val daysOfWeekBitmask: Int,
    val isEnabled: Boolean = true,
    val isStrict: Boolean = true,
    val enforceAllRules: Boolean = true
) {
    /**
     * Day index: 0 = Monday .. 6 = Sunday.
     */
    fun isDaySelected(dayIndex: Int): Boolean = (daysOfWeekBitmask and (1 shl dayIndex)) != 0

    fun isActiveAt(calendar: Calendar): Boolean {
        if (!isEnabled) return false
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val mondayIndex = when (dayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        val currentMinute = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        return if (startMinuteOfDay <= endMinuteOfDay) {
            isDaySelected(mondayIndex) && currentMinute in startMinuteOfDay until endMinuteOfDay
        } else {
            // Overnight schedule (e.g., 22:00 - 06:00)
            val prevDayIndex = (mondayIndex + 6) % 7
            (isDaySelected(mondayIndex) && currentMinute >= startMinuteOfDay) ||
                (isDaySelected(prevDayIndex) && currentMinute < endMinuteOfDay)
        }
    }

    fun formattedTimeRange(): String = "${formatMinute(startMinuteOfDay)} – ${formatMinute(endMinuteOfDay)}"

    fun formattedDaysSummary(): String {
        val labels = listOf("M", "T", "W", "T", "F", "S", "S")
        return when (daysOfWeekBitmask) {
            0b0011111 -> "Mon – Fri"
            0b1111111 -> "Every day"
            0b1100000 -> "Weekends"
            else -> labels.indices.filter { isDaySelected(it) }.joinToString(" ") { labels[it] }.ifEmpty { "No days" }
        }
    }

    companion object {
        const val WEEKDAYS_MASK = 0b0011111
        const val ALL_DAYS_MASK = 0b1111111

        fun formatMinute(minuteOfDay: Int): String {
            val h = (minuteOfDay / 60) % 24
            val m = minuteOfDay % 60
            return "%02d:%02d".format(h, m)
        }
    }
}
