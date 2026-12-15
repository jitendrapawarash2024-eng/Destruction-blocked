package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AppControlRule
import com.example.data.model.DailyFocusStats
import com.example.data.model.WorkSchedule
import kotlinx.coroutines.flow.Flow

@Dao
interface StillworkDao {

    @Query("SELECT * FROM app_control_rules ORDER BY appName ASC")
    fun observeAppRules(): Flow<List<AppControlRule>>

    @Query("SELECT * FROM app_control_rules WHERE packageName = :packageName LIMIT 1")
    suspend fun getAppRule(packageName: String): AppControlRule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppRule(rule: AppControlRule)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAppRulesIfAbsent(rules: List<AppControlRule>)

    @Query("UPDATE app_control_rules SET blockedCountToday = blockedCountToday + 1 WHERE packageName = :packageName")
    suspend fun incrementAppBlockedCount(packageName: String)

    @Query("SELECT * FROM work_schedules ORDER BY startMinuteOfDay ASC")
    fun observeWorkSchedules(): Flow<List<WorkSchedule>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(schedule: WorkSchedule): Long

    @Update
    suspend fun updateSchedule(schedule: WorkSchedule)

    @Query("DELETE FROM work_schedules WHERE id = :id")
    suspend fun deleteScheduleById(id: Long)

    @Query("SELECT COUNT(*) FROM work_schedules")
    suspend fun getScheduleCount(): Int

    @Query("SELECT * FROM daily_focus_stats WHERE dateKey = :dateKey LIMIT 1")
    fun observeStatsForDate(dateKey: String): Flow<DailyFocusStats?>

    @Query("SELECT * FROM daily_focus_stats WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getStatsForDate(dateKey: String): DailyFocusStats?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStats(stats: DailyFocusStats)
}
