package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.focusDataStore: DataStore<Preferences> by preferencesDataStore(name = "stillwork_focus_prefs")

data class ActiveTimerState(
    val isActive: Boolean = false,
    val isStrictLocked: Boolean = true,
    val sessionLabel: String = "Deep Work",
    val startEpochMs: Long = 0L,
    val endEpochMs: Long = 0L,
    val durationMinutes: Int = 25
) {
    fun remainingMs(nowMs: Long = System.currentTimeMillis()): Long =
        if (isActive) (endEpochMs - nowMs).coerceAtLeast(0L) else 0L

    fun isStillLocked(nowMs: Long = System.currentTimeMillis()): Boolean =
        isActive && isStrictLocked && nowMs < endEpochMs
}

class FocusPreferences(private val context: Context) {

    private object Keys {
        val TIMER_ACTIVE = booleanPreferencesKey("timer_active")
        val STRICT_LOCKED = booleanPreferencesKey("strict_locked")
        val SESSION_LABEL = stringPreferencesKey("session_label")
        val START_EPOCH_MS = longPreferencesKey("start_epoch_ms")
        val END_EPOCH_MS = longPreferencesKey("end_epoch_ms")
        val DURATION_MINUTES = intPreferencesKey("duration_minutes")
        val LAST_SELECTED_MINUTES = intPreferencesKey("last_selected_minutes")
    }

    val activeTimerFlow: Flow<ActiveTimerState> = context.focusDataStore.data.map { prefs ->
        val isActive = prefs[Keys.TIMER_ACTIVE] ?: false
        val endMs = prefs[Keys.END_EPOCH_MS] ?: 0L
        val now = System.currentTimeMillis()
        ActiveTimerState(
            isActive = isActive && now < endMs,
            isStrictLocked = prefs[Keys.STRICT_LOCKED] ?: true,
            sessionLabel = prefs[Keys.SESSION_LABEL] ?: "Deep Work",
            startEpochMs = prefs[Keys.START_EPOCH_MS] ?: 0L,
            endEpochMs = endMs,
            durationMinutes = prefs[Keys.DURATION_MINUTES] ?: 25
        )
    }

    val lastSelectedMinutesFlow: Flow<Int> = context.focusDataStore.data.map { prefs ->
        prefs[Keys.LAST_SELECTED_MINUTES] ?: 25
    }

    suspend fun startStrictTimer(durationMinutes: Int, sessionLabel: String) {
        val now = System.currentTimeMillis()
        val durationMs = durationMinutes.coerceAtLeast(1) * 60_000L
        context.focusDataStore.edit { prefs ->
            prefs[Keys.TIMER_ACTIVE] = true
            prefs[Keys.STRICT_LOCKED] = true
            prefs[Keys.SESSION_LABEL] = sessionLabel.ifBlank { "Deep Work" }
            prefs[Keys.START_EPOCH_MS] = now
            prefs[Keys.END_EPOCH_MS] = now + durationMs
            prefs[Keys.DURATION_MINUTES] = durationMinutes
            prefs[Keys.LAST_SELECTED_MINUTES] = durationMinutes
        }
    }

    suspend fun clearExpiredTimerIfFinished(nowMs: Long = System.currentTimeMillis()): Boolean {
        var cleared = false
        context.focusDataStore.edit { prefs ->
            val wasActive = prefs[Keys.TIMER_ACTIVE] ?: false
            val endMs = prefs[Keys.END_EPOCH_MS] ?: 0L
            if (wasActive && nowMs >= endMs) {
                prefs[Keys.TIMER_ACTIVE] = false
                cleared = true
            }
        }
        return cleared
    }

    suspend fun setLastSelectedMinutes(minutes: Int) {
        context.focusDataStore.edit { prefs ->
            prefs[Keys.LAST_SELECTED_MINUTES] = minutes
        }
    }
}
