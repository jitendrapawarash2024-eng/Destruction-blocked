package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class BlockMode {
    ALLOW,
    FEATURE_CONTROL,
    FULL_BLOCK
}

enum class AppCategory {
    SOCIAL,
    MEDIA,
    UTILITY,
    BROWSER,
    OTHER
}

@Entity(tableName = "app_control_rules")
data class AppControlRule(
    @PrimaryKey val packageName: String,
    val appName: String,
    val category: AppCategory = AppCategory.OTHER,
    val blockMode: BlockMode = BlockMode.ALLOW,
    val blockVideoPlayback: Boolean = false,
    val blockAudioPlayback: Boolean = false,
    val blockShortFormFeeds: Boolean = false,
    val customBlockedKeywords: String = "",
    val enabledPresets: String = "",
    val blockedCountToday: Int = 0,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    fun keywordList(): List<String> =
        customBlockedKeywords.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    fun presetSet(): Set<String> =
        enabledPresets.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

    fun activeFeatureCount(): Int {
        if (blockMode == BlockMode.ALLOW) return 0
        if (blockMode == BlockMode.FULL_BLOCK) return 1
        var count = 0
        if (blockVideoPlayback) count++
        if (blockAudioPlayback) count++
        if (blockShortFormFeeds) count++
        count += presetSet().size
        count += keywordList().size
        return count
    }
}
