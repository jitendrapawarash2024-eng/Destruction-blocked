package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Entity(tableName = "daily_focus_stats")
data class DailyFocusStats(
    @PrimaryKey val dateKey: String,
    val focusedMinutes: Int = 0,
    val appsBlockedCount: Int = 0,
    val featuresBlockedCount: Int = 0
) {
    companion object {
        fun todayKey(nowMs: Long = System.currentTimeMillis()): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return sdf.format(Date(nowMs))
        }
    }
}
