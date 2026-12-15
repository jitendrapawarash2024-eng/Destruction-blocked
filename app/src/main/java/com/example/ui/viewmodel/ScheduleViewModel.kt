package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.StillworkApp
import com.example.data.model.DailyFocusStats
import com.example.data.model.WorkSchedule
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ScheduleUiState(
    val schedules: List<WorkSchedule> = emptyList(),
    val activeScheduleId: Long? = null,
    val isStrictLocked: Boolean = false,
    val todayStats: DailyFocusStats = DailyFocusStats(DailyFocusStats.todayKey())
)

class ScheduleViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as StillworkApp
    private val repository = app.focusRepository

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val uiState: StateFlow<ScheduleUiState> = combine(
        repository.schedulesFlow,
        repository.activeTimerFlow,
        repository.observeTodayStats()
    ) { schedules, timer, stats ->
        val status = repository.evaluateProtectionStatus(timer, schedules)
        ScheduleUiState(
            schedules = schedules,
            activeScheduleId = status.activeSchedule?.id,
            isStrictLocked = status.isStrictLocked,
            todayStats = stats
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ScheduleUiState()
    )

    fun toggleScheduleEnabled(schedule: WorkSchedule) {
        viewModelScope.launch {
            val ok = repository.saveWorkSchedule(schedule.copy(isEnabled = !schedule.isEnabled))
            if (!ok) {
                _toastEvents.emit("Strict lock active: this schedule cannot be turned off while running.")
            }
        }
    }

    fun saveSchedule(schedule: WorkSchedule) {
        viewModelScope.launch {
            val ok = repository.saveWorkSchedule(schedule)
            if (!ok) {
                _toastEvents.emit("Strict lock active: active schedule protections cannot be weakened.")
            }
        }
    }

    fun deleteSchedule(schedule: WorkSchedule) {
        viewModelScope.launch {
            val ok = repository.deleteWorkSchedule(schedule)
            if (!ok) {
                _toastEvents.emit("Strict lock active: active schedule cannot be deleted until it ends.")
            }
        }
    }
}
