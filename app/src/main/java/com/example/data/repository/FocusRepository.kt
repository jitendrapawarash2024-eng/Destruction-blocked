package com.example.data.repository

import com.example.data.local.ActiveTimerState
import com.example.data.local.FocusPreferences
import com.example.data.local.StillworkDao
import com.example.data.model.AppControlRule
import com.example.data.model.BlockMode
import com.example.data.model.DailyFocusStats
import com.example.data.model.WorkSchedule
import com.example.domain.FeaturePresets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.util.Calendar

data class ProtectionStatus(
    val timerState: ActiveTimerState = ActiveTimerState(),
    val activeSchedule: WorkSchedule? = null,
    val isBlockingActive: Boolean = false,
    val isStrictLocked: Boolean = false
)

class FocusRepository(
    private val dao: StillworkDao,
    private val prefs: FocusPreferences,
    private val installedAppsRepository: InstalledAppsRepository
) {
    val appRulesFlow: Flow<List<AppControlRule>> = dao.observeAppRules()
    val schedulesFlow: Flow<List<WorkSchedule>> = dao.observeWorkSchedules()
    val activeTimerFlow: Flow<ActiveTimerState> = prefs.activeTimerFlow
    val lastSelectedMinutesFlow: Flow<Int> = prefs.lastSelectedMinutesFlow

    fun observeTodayStats(): Flow<DailyFocusStats> =
        dao.observeStatsForDate(DailyFocusStats.todayKey()).combine(
            prefs.activeTimerFlow
        ) { stats, _ ->
            stats ?: DailyFocusStats(dateKey = DailyFocusStats.todayKey())
        }

    fun evaluateProtectionStatus(
        timer: ActiveTimerState,
        schedules: List<WorkSchedule>,
        nowMs: Long = System.currentTimeMillis()
    ): ProtectionStatus {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val activeSchedule = schedules.firstOrNull { it.isActiveAt(cal) }
        val timerActive = timer.isActive && nowMs < timer.endEpochMs
        val strictLocked = (timerActive && timer.isStrictLocked) || (activeSchedule?.isStrict == true)
        return ProtectionStatus(
            timerState = timer,
            activeSchedule = activeSchedule,
            isBlockingActive = timerActive || activeSchedule != null,
            isStrictLocked = strictLocked
        )
    }

    suspend fun getCurrentProtectionStatus(nowMs: Long = System.currentTimeMillis()): ProtectionStatus {
        val timer = prefs.activeTimerFlow.first()
        val schedules = dao.observeWorkSchedules().first()
        return evaluateProtectionStatus(timer, schedules, nowMs)
    }

    suspend fun syncInstalledAppsAndSeedDefaults() {
        val installed = installedAppsRepository.getLaunchableApps()
        val seededRules = installed.map { app ->
            FeaturePresets.defaultRuleForPackage(app.packageName, app.appName)
        }
        if (seededRules.isNotEmpty()) {
            dao.insertAppRulesIfAbsent(seededRules)
        }

        // Seed default weekday work-hours schedule if none exist yet
        if (dao.getScheduleCount() == 0) {
            dao.upsertSchedule(
                WorkSchedule(
                    title = "Weekday Work Hours",
                    startMinuteOfDay = 9 * 60,
                    endMinuteOfDay = 17 * 60,
                    daysOfWeekBitmask = WorkSchedule.WEEKDAYS_MASK,
                    isEnabled = false,
                    isStrict = true,
                    enforceAllRules = true
                )
            )
        }
    }

    suspend fun startStrictTimer(durationMinutes: Int, sessionLabel: String) {
        prefs.startStrictTimer(durationMinutes, sessionLabel)
    }

    suspend fun completeTimerIfExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        val timer = prefs.activeTimerFlow.first()
        val cleared = prefs.clearExpiredTimerIfFinished(nowMs)
        if (cleared && timer.durationMinutes > 0) {
            addFocusedMinutes(timer.durationMinutes)
        }
        return cleared
    }

    suspend fun addFocusedMinutes(minutes: Int) {
        val key = DailyFocusStats.todayKey()
        val existing = dao.getStatsForDate(key) ?: DailyFocusStats(dateKey = key)
        dao.upsertStats(existing.copy(focusedMinutes = existing.focusedMinutes + minutes))
    }

    suspend fun recordBlockedAppAttempt(packageName: String) {
        dao.incrementAppBlockedCount(packageName)
        val key = DailyFocusStats.todayKey()
        val existing = dao.getStatsForDate(key) ?: DailyFocusStats(dateKey = key)
        dao.upsertStats(existing.copy(appsBlockedCount = existing.appsBlockedCount + 1))
    }

    suspend fun recordBlockedFeatureAttempt(packageName: String) {
        dao.incrementAppBlockedCount(packageName)
        val key = DailyFocusStats.todayKey()
        val existing = dao.getStatsForDate(key) ?: DailyFocusStats(dateKey = key)
        dao.upsertStats(existing.copy(featuresBlockedCount = existing.featuresBlockedCount + 1))
    }

    /**
     * Strict-Lock safe rule update:
     * When strict lock is active, users can tighten protections (e.g., ALLOW -> FULL_BLOCK or
     * adding blocked features/keywords), but cannot loosen or remove active protections.
     */
    suspend fun updateAppRule(newRule: AppControlRule): Boolean {
        val status = getCurrentProtectionStatus()
        if (status.isStrictLocked) {
            val existing = dao.getAppRule(newRule.packageName)
            if (existing != null && !isStrictnessPreserved(existing, newRule)) {
                return false
            }
        }
        dao.upsertAppRule(newRule.copy(updatedAtEpochMs = System.currentTimeMillis()))
        return true
    }

    suspend fun saveWorkSchedule(schedule: WorkSchedule): Boolean {
        val status = getCurrentProtectionStatus()
        if (status.isStrictLocked && status.activeSchedule?.id == schedule.id) {
            // Cannot disable or weaken an active strict schedule while running
            if (!schedule.isEnabled || !schedule.isStrict) return false
        }
        dao.upsertSchedule(schedule)
        return true
    }

    suspend fun deleteWorkSchedule(schedule: WorkSchedule): Boolean {
        val status = getCurrentProtectionStatus()
        if (status.isStrictLocked && status.activeSchedule?.id == schedule.id) {
            return false
        }
        dao.deleteScheduleById(schedule.id)
        return true
    }

    companion object {
        fun isStrictnessPreserved(oldRule: AppControlRule, newRule: AppControlRule): Boolean {
            if (oldRule.blockMode == BlockMode.FULL_BLOCK && newRule.blockMode != BlockMode.FULL_BLOCK) {
                return false
            }
            if (oldRule.blockMode == BlockMode.FEATURE_CONTROL && newRule.blockMode == BlockMode.ALLOW) {
                return false
            }
            if (newRule.blockMode == BlockMode.FULL_BLOCK) {
                return true
            }
            if (oldRule.blockVideoPlayback && !newRule.blockVideoPlayback) return false
            if (oldRule.blockAudioPlayback && !newRule.blockAudioPlayback) return false
            if (oldRule.blockShortFormFeeds && !newRule.blockShortFormFeeds) return false
            if (!newRule.presetSet().containsAll(oldRule.presetSet())) return false
            if (!newRule.keywordList().map { it.lowercase() }.containsAll(oldRule.keywordList().map { it.lowercase() })) {
                return false
            }
            return true
        }
    }
}
