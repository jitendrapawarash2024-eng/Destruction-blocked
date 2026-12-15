package com.example.ui.viewmodel

import android.app.Application
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.StillworkApp
import com.example.data.model.AppCategory
import com.example.data.model.AppControlRule
import com.example.data.model.BlockMode
import com.example.domain.FeaturePresets
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppFilterTab(val label: String) {
    ALL("All Apps"),
    GUARDED("Guarded"),
    SOCIAL("Social"),
    MEDIA_FILES("Media & Files"),
    BROWSERS("Browsers")
}

data class AppsUiState(
    val searchQuery: String = "",
    val selectedTab: AppFilterTab = AppFilterTab.ALL,
    val allRules: List<AppControlRule> = emptyList(),
    val filteredRules: List<AppControlRule> = emptyList(),
    val isStrictLocked: Boolean = false,
    val youtubeRule: AppControlRule? = null,
    val googleFilesRule: AppControlRule? = null,
    val isRefreshingApps: Boolean = false
)

class AppsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as StillworkApp
    private val repository = app.focusRepository
    private val appsRepo = app.installedAppsRepository

    private val searchQueryFlow = MutableStateFlow("")
    private val selectedTabFlow = MutableStateFlow(AppFilterTab.ALL)
    private val isRefreshingFlow = MutableStateFlow(false)

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val uiState: StateFlow<AppsUiState> = combine(
        searchQueryFlow,
        selectedTabFlow,
        repository.appRulesFlow,
        repository.activeTimerFlow,
        repository.schedulesFlow,
        isRefreshingFlow
    ) { values ->
        val query = values[0] as String
        val tab = values[1] as AppFilterTab
        @Suppress("UNCHECKED_CAST")
        val rules = values[2] as List<AppControlRule>
        val timer = values[3] as com.example.data.local.ActiveTimerState
        @Suppress("UNCHECKED_CAST")
        val schedules = values[4] as List<com.example.data.model.WorkSchedule>
        val refreshing = values[5] as Boolean

        val status = repository.evaluateProtectionStatus(timer, schedules)
        val filtered = rules.filter { rule ->
            val matchesQuery = query.isBlank() ||
                rule.appName.contains(query, ignoreCase = true) ||
                rule.packageName.contains(query, ignoreCase = true)
            val matchesTab = when (tab) {
                AppFilterTab.ALL -> true
                AppFilterTab.GUARDED -> rule.blockMode != BlockMode.ALLOW
                AppFilterTab.SOCIAL -> rule.category == AppCategory.SOCIAL
                AppFilterTab.MEDIA_FILES -> rule.category == AppCategory.MEDIA || rule.category == AppCategory.UTILITY
                AppFilterTab.BROWSERS -> rule.category == AppCategory.BROWSER
            }
            matchesQuery && matchesTab
        }.sortedWith(
            compareByDescending<AppControlRule> { it.blockMode != BlockMode.ALLOW }
                .thenBy { it.appName.lowercase() }
        )

        AppsUiState(
            searchQuery = query,
            selectedTab = tab,
            allRules = rules,
            filteredRules = filtered,
            isStrictLocked = status.isStrictLocked,
            youtubeRule = rules.firstOrNull { it.packageName == FeaturePresets.PKG_YOUTUBE },
            googleFilesRule = rules.firstOrNull { it.packageName == FeaturePresets.PKG_GOOGLE_FILES },
            isRefreshingApps = refreshing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppsUiState()
    )

    fun refreshInstalledApps() {
        viewModelScope.launch {
            isRefreshingFlow.value = true
            repository.syncInstalledAppsAndSeedDefaults()
            isRefreshingFlow.value = false
        }
    }

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun selectTab(tab: AppFilterTab) {
        selectedTabFlow.value = tab
    }

    fun loadAppIcon(packageName: String): Drawable? = appsRepo.getAppIcon(packageName)

    fun saveRule(updatedRule: AppControlRule) {
        viewModelScope.launch {
            val ok = repository.updateAppRule(updatedRule)
            if (!ok) {
                _toastEvents.emit("Strict lock active: you can add blocks, but cannot loosen active protections until the timer ends.")
            }
        }
    }

    fun quickToggleYouTubeShorts() {
        val yt = uiState.value.youtubeRule ?: AppControlRule(
            packageName = FeaturePresets.PKG_YOUTUBE,
            appName = "YouTube",
            category = AppCategory.MEDIA,
            blockMode = BlockMode.FEATURE_CONTROL
        )
        val presets = yt.presetSet().toMutableSet()
        val currentlyGuarded = yt.blockShortFormFeeds || FeaturePresets.YT_SHORTS in presets
        val updated = if (currentlyGuarded) {
            presets.remove(FeaturePresets.YT_SHORTS)
            yt.copy(
                blockShortFormFeeds = false,
                enabledPresets = presets.joinToString(","),
                blockMode = if (presets.isEmpty() && !yt.blockVideoPlayback && !yt.blockAudioPlayback && yt.keywordList().isEmpty()) {
                    BlockMode.ALLOW
                } else {
                    BlockMode.FEATURE_CONTROL
                }
            )
        } else {
            presets.add(FeaturePresets.YT_SHORTS)
            yt.copy(
                blockMode = if (yt.blockMode == BlockMode.FULL_BLOCK) BlockMode.FULL_BLOCK else BlockMode.FEATURE_CONTROL,
                blockShortFormFeeds = true,
                enabledPresets = presets.joinToString(",")
            )
        }
        saveRule(updated)
    }

    fun quickToggleGoogleFilesMedia() {
        val files = uiState.value.googleFilesRule ?: AppControlRule(
            packageName = FeaturePresets.PKG_GOOGLE_FILES,
            appName = "Files by Google",
            category = AppCategory.UTILITY,
            blockMode = BlockMode.FEATURE_CONTROL
        )
        val presets = files.presetSet().toMutableSet()
        val currentlyGuarded = files.blockVideoPlayback || files.blockAudioPlayback ||
            FeaturePresets.FILES_VIDEOS in presets || FeaturePresets.FILES_AUDIO in presets
        val updated = if (currentlyGuarded) {
            presets.remove(FeaturePresets.FILES_VIDEOS)
            presets.remove(FeaturePresets.FILES_AUDIO)
            files.copy(
                blockVideoPlayback = false,
                blockAudioPlayback = false,
                enabledPresets = presets.joinToString(","),
                blockMode = if (presets.isEmpty() && !files.blockShortFormFeeds && files.keywordList().isEmpty()) {
                    BlockMode.ALLOW
                } else {
                    BlockMode.FEATURE_CONTROL
                }
            )
        } else {
            presets.add(FeaturePresets.FILES_VIDEOS)
            presets.add(FeaturePresets.FILES_AUDIO)
            files.copy(
                blockMode = if (files.blockMode == BlockMode.FULL_BLOCK) BlockMode.FULL_BLOCK else BlockMode.FEATURE_CONTROL,
                blockVideoPlayback = true,
                blockAudioPlayback = true,
                enabledPresets = presets.joinToString(",")
            )
        }
        saveRule(updated)
    }
}
