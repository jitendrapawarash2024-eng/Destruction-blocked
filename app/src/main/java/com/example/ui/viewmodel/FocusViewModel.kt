package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.StillworkApp
import com.example.data.model.BlockMode
import com.example.data.model.DailyFocusStats
import com.example.data.model.WorkSchedule
import com.example.data.repository.ProtectionStatus
import com.example.domain.FeaturePresets
import com.example.service.FocusTimerService
import com.example.service.PermissionHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class FocusUiState(
    val isAccessibilityEnabled: Boolean = false,
    val selectedDurationMinutes: Int = 25,
    val sessionLabelInput: String = "Deep Work",
    val protectionStatus: ProtectionStatus = ProtectionStatus(),
    val remainingMs: Long = 0L,
    val progressFraction: Float = 0f,
    val todayStats: DailyFocusStats = DailyFocusStats(DailyFocusStats.todayKey()),
    val fullBlockedCount: Int = 0,
    val featureControlledCount: Int = 0,
    val isYoutubeShortsGuarded: Boolean = false,
    val isGoogleFilesMediaGuarded: Boolean = false
)

class FocusViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as StillworkApp
    private val repository = app.focusRepository

    private val accessibilityEnabledFlow = MutableStateFlow(
        PermissionHelper.isAccessibilityServiceEnabled(application)
    )
    private val selectedMinutesFlow = MutableStateFlow(25)
    private val sessionLabelFlow = MutableStateFlow("Deep Work")
    private val tickerNowFlow = MutableStateFlow(System.currentTimeMillis())

    val uiState: StateFlow<FocusUiState> = combine(
        accessibilityEnabledFlow,
        selectedMinutesFlow,
        sessionLabelFlow,
        tickerNowFlow,
        repository.activeTimerFlow,
        repository.schedulesFlow,
        repository.appRulesFlow,
        repository.observeTodayStats()
    ) { values ->
        val a11yEnabled = values[0] as Boolean
        val selectedMin = values[1] as Int
        val label = values[2] as String
        val nowMs = values[3] as Long
        val timer = values[4] as com.example.data.local.ActiveTimerState
        @Suppress("UNCHECKED_CAST")
        val schedules = values[5] as List<WorkSchedule>
        @Suppress("UNCHECKED_CAST")
        val rules = values[6] as List<com.example.data.model.AppControlRule>
        val stats = values[7] as DailyFocusStats

        val status = repository.evaluateProtectionStatus(timer, schedules, nowMs)
        val totalDurationMs = (timer.endEpochMs - timer.startEpochMs).coerceAtLeast(1L)
        val remainingMs = timer.remainingMs(nowMs)
        val fraction = if (timer.isActive && nowMs < timer.endEpochMs) {
            (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        val ytRule = rules.firstOrNull { it.packageName == FeaturePresets.PKG_YOUTUBE }
        val filesRule = rules.firstOrNull { it.packageName == FeaturePresets.PKG_GOOGLE_FILES }

        FocusUiState(
            isAccessibilityEnabled = a11yEnabled,
            selectedDurationMinutes = selectedMin,
            sessionLabelInput = label,
            protectionStatus = status,
            remainingMs = remainingMs,
            progressFraction = fraction,
            todayStats = stats,
            fullBlockedCount = rules.count { it.blockMode == BlockMode.FULL_BLOCK },
            featureControlledCount = rules.count { it.blockMode == BlockMode.FEATURE_CONTROL },
            isYoutubeShortsGuarded = ytRule?.let {
                it.blockMode == BlockMode.FULL_BLOCK ||
                    (it.blockMode == BlockMode.FEATURE_CONTROL &&
                        (it.blockShortFormFeeds || FeaturePresets.YT_SHORTS in it.presetSet()))
            } ?: false,
            isGoogleFilesMediaGuarded = filesRule?.let {
                it.blockMode == BlockMode.FULL_BLOCK ||
                    (it.blockMode == BlockMode.FEATURE_CONTROL &&
                        (it.blockVideoPlayback || it.blockAudioPlayback ||
                            FeaturePresets.FILES_VIDEOS in it.presetSet() ||
                            FeaturePresets.FILES_AUDIO in it.presetSet()))
            } ?: false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FocusUiState()
    )

    init {
        viewModelScope.launch {
            repository.lastSelectedMinutesFlow.collect { saved ->
                selectedMinutesFlow.value = saved
            }
        }
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                tickerNowFlow.value = now
                repository.completeTimerIfExpired(now)
                delay(1_000L)
            }
        }
    }

    fun refreshAccessibilityStatus() {
        accessibilityEnabledFlow.value = PermissionHelper.isAccessibilityServiceEnabled(getApplication())
    }

    fun selectDurationMinutes(minutes: Int) {
        selectedMinutesFlow.value = minutes.coerceIn(1, 480)
    }

    fun updateSessionLabel(label: String) {
        sessionLabelFlow.value = label.take(32)
    }

    fun startStrictFocusSession() {
        val current = uiState.value
        if (current.protectionStatus.timerState.isStillLocked()) return
        val minutes = current.selectedDurationMinutes.coerceIn(1, 480)
        val label = current.sessionLabelInput.trim().ifEmpty { "Deep Work" }

        viewModelScope.launch {
            repository.startStrictTimer(minutes, label)
            FocusTimerService.start(getApplication())
            tickerNowFlow.value = System.currentTimeMillis()
        }
    }
}
