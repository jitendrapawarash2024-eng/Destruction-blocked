package com.example

import com.example.data.model.AppCategory
import com.example.data.model.AppControlRule
import com.example.data.model.BlockMode
import com.example.data.model.WorkSchedule
import com.example.data.repository.FocusRepository
import com.example.domain.AccessibilityRuleEvaluator
import com.example.domain.BlockVerdict
import com.example.domain.FeaturePresets
import com.example.domain.ScreenSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class RuleEngineAndScheduleTest {

    @Test
    fun `blocks entire social app when full block enabled`() {
        val rule = AppControlRule(
            packageName = FeaturePresets.PKG_INSTAGRAM,
            appName = "Instagram",
            category = AppCategory.SOCIAL,
            blockMode = BlockMode.FULL_BLOCK
        )
        val snapshot = ScreenSnapshot(packageName = FeaturePresets.PKG_INSTAGRAM)
        val verdict = AccessibilityRuleEvaluator.evaluate(snapshot, rule, isBlockingActive = true)
        assertTrue(verdict is BlockVerdict.BlockFullApp)
    }

    @Test
    fun `blocks youtube shorts while allowing normal youtube videos`() {
        val ytRule = FeaturePresets.defaultRuleForPackage(FeaturePresets.PKG_YOUTUBE, "YouTube")

        val shortsSnapshot = ScreenSnapshot(
            packageName = FeaturePresets.PKG_YOUTUBE,
            viewIds = listOf("com.google.android.youtube:id/reel_player_page_container"),
            selectedLabels = listOf("Shorts")
        )
        val shortsVerdict = AccessibilityRuleEvaluator.evaluate(shortsSnapshot, ytRule, isBlockingActive = true)
        assertTrue(shortsVerdict is BlockVerdict.BlockFeature)
        assertEquals("YouTube Shorts", (shortsVerdict as BlockVerdict.BlockFeature).featureReason)

        val normalVideoSnapshot = ScreenSnapshot(
            packageName = FeaturePresets.PKG_YOUTUBE,
            viewIds = listOf("com.google.android.youtube:id/watch_player"),
            texts = listOf("Kotlin Coroutines Deep Dive"),
            selectedLabels = listOf("Subscriptions")
        )
        val normalVerdict = AccessibilityRuleEvaluator.evaluate(normalVideoSnapshot, ytRule, isBlockingActive = true)
        assertEquals(BlockVerdict.Allow, normalVerdict)
    }

    @Test
    fun `blocks video and audio playback in google files while allowing documents`() {
        val filesRule = FeaturePresets.defaultRuleForPackage(FeaturePresets.PKG_GOOGLE_FILES, "Files by Google")

        val videoPlaybackSnapshot = ScreenSnapshot(
            packageName = FeaturePresets.PKG_GOOGLE_FILES,
            viewIds = listOf("com.google.android.apps.nbu.files:id/exo_content_frame"),
            classNames = listOf("androidx.media3.ui.PlayerView"),
            hasSeekBar = true
        )
        val videoVerdict = AccessibilityRuleEvaluator.evaluate(videoPlaybackSnapshot, filesRule, isBlockingActive = true)
        assertTrue(videoVerdict is BlockVerdict.BlockFeature)
        assertTrue((videoVerdict as BlockVerdict.BlockFeature).preferShieldOverBack)

        val audioCategorySnapshot = ScreenSnapshot(
            packageName = FeaturePresets.PKG_GOOGLE_FILES,
            viewIds = listOf("com.google.android.apps.nbu.files:id/toolbar"),
            texts = listOf("Audio"),
            selectedLabels = listOf("Audio")
        )
        val audioVerdict = AccessibilityRuleEvaluator.evaluate(audioCategorySnapshot, filesRule, isBlockingActive = true)
        assertTrue(audioVerdict is BlockVerdict.BlockFeature)

        val docsSnapshot = ScreenSnapshot(
            packageName = FeaturePresets.PKG_GOOGLE_FILES,
            viewIds = listOf("com.google.android.apps.nbu.files:id/toolbar"),
            texts = listOf("Documents & Other"),
            selectedLabels = listOf("Documents")
        )
        val docsVerdict = AccessibilityRuleEvaluator.evaluate(docsSnapshot, filesRule, isBlockingActive = true)
        assertEquals(BlockVerdict.Allow, docsVerdict)
    }

    @Test
    fun `blocks custom feature keywords in any arbitrary app`() {
        val customAppRule = AppControlRule(
            packageName = "com.custom.superapp",
            appName = "SuperApp",
            blockMode = BlockMode.FEATURE_CONTROL,
            customBlockedKeywords = "Games, Live Streams"
        )

        val snapshot = ScreenSnapshot(
            packageName = "com.custom.superapp",
            texts = listOf("Home", "Games", "Inbox")
        )
        val verdict = AccessibilityRuleEvaluator.evaluate(snapshot, customAppRule, isBlockingActive = true)
        assertTrue(verdict is BlockVerdict.BlockFeature)
    }

    @Test
    fun `blocks youtube shorts url in chrome`() {
        val chromeRule = FeaturePresets.defaultRuleForPackage("com.android.chrome", "Chrome")
        val snapshot = ScreenSnapshot(
            packageName = "com.android.chrome",
            urlBarTexts = listOf("https://m.youtube.com/shorts/abc123")
        )
        val verdict = AccessibilityRuleEvaluator.evaluate(snapshot, chromeRule, isBlockingActive = true)
        assertTrue(verdict is BlockVerdict.BlockFeature)
    }

    @Test
    fun `strict lock allows tightening rules and rejects loosening rules`() {
        val strictExisting = AppControlRule(
            packageName = FeaturePresets.PKG_GOOGLE_FILES,
            appName = "Files by Google",
            blockMode = BlockMode.FEATURE_CONTROL,
            blockVideoPlayback = true,
            blockAudioPlayback = true,
            customBlockedKeywords = "Movies"
        )

        val loosenedToAllow = strictExisting.copy(blockMode = BlockMode.ALLOW)
        assertFalse(FocusRepository.isStrictnessPreserved(strictExisting, loosenedToAllow))

        val loosenedVideo = strictExisting.copy(blockVideoPlayback = false)
        assertFalse(FocusRepository.isStrictnessPreserved(strictExisting, loosenedVideo))

        val tightenedToFull = strictExisting.copy(blockMode = BlockMode.FULL_BLOCK)
        assertTrue(FocusRepository.isStrictnessPreserved(strictExisting, tightenedToFull))

        val tightenedKeyword = strictExisting.copy(customBlockedKeywords = "Movies, Music")
        assertTrue(FocusRepository.isStrictnessPreserved(strictExisting, tightenedKeyword))
    }

    @Test
    fun `work schedule matches weekday active hours and excludes weekend`() {
        val schedule = WorkSchedule(
            id = 1,
            title = "Work Hours",
            startMinuteOfDay = 9 * 60,
            endMinuteOfDay = 17 * 60,
            daysOfWeekBitmask = WorkSchedule.WEEKDAYS_MASK,
            isEnabled = true,
            isStrict = true
        )

        val monday10am = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 30)
        }
        assertTrue(schedule.isActiveAt(monday10am))

        val sunday10am = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 30)
        }
        assertFalse(schedule.isActiveAt(sunday10am))
    }
}
