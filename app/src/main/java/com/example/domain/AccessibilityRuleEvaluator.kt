package com.example.domain

import com.example.data.model.AppControlRule
import com.example.data.model.BlockMode

data class ScreenSnapshot(
    val packageName: String,
    val viewIds: List<String> = emptyList(),
    val texts: List<String> = emptyList(),
    val selectedLabels: List<String> = emptyList(),
    val classNames: List<String> = emptyList(),
    val urlBarTexts: List<String> = emptyList(),
    val hasSeekBar: Boolean = false
)

sealed class BlockVerdict {
    data object Allow : BlockVerdict()
    data class BlockFullApp(val appName: String, val packageName: String) : BlockVerdict()
    data class BlockFeature(
        val appName: String,
        val packageName: String,
        val featureReason: String,
        val preferShieldOverBack: Boolean = false
    ) : BlockVerdict()
}

object AccessibilityRuleEvaluator {

    private val youtubeShortsViewIds = listOf(
        "reel_recycler",
        "reel_player_page_container",
        "reel_watch_fragment_root",
        "reel_main_container",
        "shorts_player",
        "reel_progress_bar",
        "reel_vod_player"
    )

    private val instagramReelsIds = listOf(
        "clips_viewer_view_pager",
        "clips_video_container",
        "reel_viewer_root"
    )

    private val videoClassHints = listOf(
        "videoview",
        "playerview",
        "styledplayerview",
        "exoplayerview",
        "surfaceview",
        "textureview"
    )

    private val videoIdHints = listOf(
        "video_player",
        "exo_overlay",
        "exo_content_frame",
        "player_view",
        "video_view",
        "video_surface",
        "media_controller",
        "play_pause_button"
    )

    private val audioIdHints = listOf(
        "audio_player",
        "music_player",
        "mini_player",
        "audio_play",
        "track_progress",
        "waveform"
    )

    private val socialDomains = listOf(
        "instagram.com",
        "tiktok.com",
        "facebook.com",
        "fb.watch",
        "x.com",
        "twitter.com",
        "reddit.com",
        "snapchat.com",
        "threads.net"
    )

    private val streamingDomains = listOf(
        "netflix.com",
        "primevideo.com",
        "twitch.tv",
        "hotstar.com",
        "disneyplus.com"
    )

    fun evaluate(
        snapshot: ScreenSnapshot,
        rule: AppControlRule?,
        isBlockingActive: Boolean
    ): BlockVerdict {
        if (!isBlockingActive || rule == null || rule.blockMode == BlockMode.ALLOW) {
            return BlockVerdict.Allow
        }

        if (rule.blockMode == BlockMode.FULL_BLOCK) {
            return BlockVerdict.BlockFullApp(
                appName = rule.appName,
                packageName = rule.packageName
            )
        }

        val presets = rule.presetSet()
        val lowerIds = snapshot.viewIds.map { it.lowercase() }
        val lowerTexts = snapshot.texts.map { it.lowercase() }
        val lowerSelected = snapshot.selectedLabels.map { it.lowercase() }
        val lowerClasses = snapshot.classNames.map { it.lowercase() }
        val lowerUrls = snapshot.urlBarTexts.map { it.lowercase() }

        // 1. YouTube specific feature detection
        if (rule.packageName == FeaturePresets.PKG_YOUTUBE) {
            if (rule.blockShortFormFeeds || FeaturePresets.YT_SHORTS in presets) {
                val hasShortsView = lowerIds.any { id -> youtubeShortsViewIds.any { hint -> id.contains(hint) } }
                val hasShortsTabSelected = lowerSelected.any { it == "shorts" || it.contains("shorts") }
                if (hasShortsView || hasShortsTabSelected) {
                    return BlockVerdict.BlockFeature(
                        appName = rule.appName,
                        packageName = rule.packageName,
                        featureReason = "YouTube Shorts",
                        preferShieldOverBack = false
                    )
                }
            }
            if (FeaturePresets.YT_HOME_FEED in presets) {
                val onHomeSelected = lowerSelected.any { it == "home" || it == "explore" }
                if (onHomeSelected) {
                    return BlockVerdict.BlockFeature(
                        appName = rule.appName,
                        packageName = rule.packageName,
                        featureReason = "YouTube Home Feed"
                    )
                }
            }
            if (FeaturePresets.YT_COMMENTS in presets) {
                val commentsOpen = lowerIds.any { it.contains("comment_composer") || it.contains("comments_entry_point") && false } ||
                    lowerTexts.any { it == "comments" || it.startsWith("comments ") } &&
                    lowerIds.any { it.contains("engagement_panel") }
                if (commentsOpen) {
                    return BlockVerdict.BlockFeature(
                        appName = rule.appName,
                        packageName = rule.packageName,
                        featureReason = "YouTube Comments"
                    )
                }
            }
        }

        // 2. Google Files specific feature detection (Videos, Audio clips, Media Browse)
        if (rule.packageName == FeaturePresets.PKG_GOOGLE_FILES) {
            if (rule.blockVideoPlayback || FeaturePresets.FILES_VIDEOS in presets) {
                val inVideoPlayer = lowerIds.any { id ->
                    id.contains("video_player") || id.contains("exo_") || id.contains("video_controls")
                } || (snapshot.hasSeekBar && lowerClasses.any { cls -> videoClassHints.any { cls.contains(it) } })
                val inVideosCategory = lowerTexts.any { it == "videos" } &&
                    (lowerSelected.any { it.contains("videos") } || lowerIds.any { it.contains("category_videos") || it.contains("toolbar") })
                if (inVideoPlayer || inVideosCategory) {
                    return BlockVerdict.BlockFeature(
                        appName = rule.appName,
                        packageName = rule.packageName,
                        featureReason = "Videos & Video Player in Files",
                        preferShieldOverBack = inVideoPlayer
                    )
                }
            }
            if (rule.blockAudioPlayback || FeaturePresets.FILES_AUDIO in presets) {
                val inAudioPlayer = lowerIds.any { id ->
                    id.contains("audio_player") || id.contains("audio_controls") || id.contains("audio_bar")
                }
                val inAudioCategory = lowerTexts.any { it == "audio" || it == "music" } &&
                    (lowerSelected.any { it.contains("audio") } || lowerIds.any { it.contains("toolbar") })
                if (inAudioPlayer || inAudioCategory) {
                    return BlockVerdict.BlockFeature(
                        appName = rule.appName,
                        packageName = rule.packageName,
                        featureReason = "Audio Clips in Files",
                        preferShieldOverBack = inAudioPlayer
                    )
                }
            }
            if (FeaturePresets.FILES_BROWSE_MEDIA in presets) {
                if (lowerSelected.any { it == "images" || it == "videos" || it == "audio" } ||
                    lowerTexts.any { it == "images" && lowerIds.any { id -> id.contains("toolbar") } }
                ) {
                    return BlockVerdict.BlockFeature(
                        appName = rule.appName,
                        packageName = rule.packageName,
                        featureReason = "Media Browse in Files"
                    )
                }
            }
        }

        // 3. Instagram presets
        if (rule.packageName == FeaturePresets.PKG_INSTAGRAM) {
            if (rule.blockShortFormFeeds || FeaturePresets.IG_REELS in presets) {
                val inReels = lowerIds.any { id -> instagramReelsIds.any { id.contains(it) } } ||
                    lowerSelected.any { it.contains("reels") }
                if (inReels) {
                    return BlockVerdict.BlockFeature(rule.appName, rule.packageName, "Instagram Reels")
                }
            }
            if (FeaturePresets.IG_EXPLORE in presets) {
                if (lowerSelected.any { it.contains("search and explore") || it == "explore" }) {
                    return BlockVerdict.BlockFeature(rule.appName, rule.packageName, "Instagram Explore")
                }
            }
            if (FeaturePresets.IG_STORIES in presets) {
                if (lowerIds.any { it.contains("reel_viewer_image_view") || it.contains("stories_ring") && false || it.contains("story_viewer") }) {
                    return BlockVerdict.BlockFeature(rule.appName, rule.packageName, "Instagram Stories")
                }
            }
        }

        // 4. WhatsApp Updates / Status
        if (rule.packageName == FeaturePresets.PKG_WHATSAPP || rule.packageName == FeaturePresets.PKG_WHATSAPP_BUSINESS) {
            if (FeaturePresets.WA_UPDATES in presets && lowerSelected.any { it.contains("updates") || it.contains("status") }) {
                return BlockVerdict.BlockFeature(rule.appName, rule.packageName, "WhatsApp Updates & Status")
            }
        }

        // 5. Browser URL & Site Blocker
        if (rule.packageName in FeaturePresets.browserPackages && lowerUrls.isNotEmpty()) {
            if (rule.blockShortFormFeeds || FeaturePresets.BROWSER_SHORTS_URLS in presets) {
                if (lowerUrls.any { it.contains("youtube.com/shorts") || it.contains("youtu.be/shorts") }) {
                    return BlockVerdict.BlockFeature(rule.appName, rule.packageName, "YouTube Shorts in Browser")
                }
            }
            if (FeaturePresets.BROWSER_SOCIAL_URLS in presets) {
                val hit = socialDomains.firstOrNull { domain -> lowerUrls.any { it.contains(domain) } }
                if (hit != null) {
                    return BlockVerdict.BlockFeature(rule.appName, rule.packageName, "Blocked Site ($hit)")
                }
            }
            if (FeaturePresets.BROWSER_STREAMING_URLS in presets) {
                val hit = streamingDomains.firstOrNull { domain -> lowerUrls.any { it.contains(domain) } }
                if (hit != null) {
                    return BlockVerdict.BlockFeature(rule.appName, rule.packageName, "Streaming Site ($hit)")
                }
            }
        }

        // 6. Universal Media & Entertainment Detectors (for ANY app on the device!)
        if (rule.blockShortFormFeeds) {
            val shortKeywordHit = lowerSelected.any { it == "shorts" || it == "reels" || it == "spotlight" } ||
                lowerIds.any { it.contains("shorts") || it.contains("reels_viewer") || it.contains("clips_viewer") }
            if (shortKeywordHit) {
                return BlockVerdict.BlockFeature(
                    appName = rule.appName,
                    packageName = rule.packageName,
                    featureReason = "Short-Form Video Feed"
                )
            }
        }

        if (rule.blockVideoPlayback) {
            val hasVideoSurface = lowerClasses.any { cls -> videoClassHints.any { cls.contains(it) } } &&
                (snapshot.hasSeekBar || lowerIds.any { id -> videoIdHints.any { id.contains(it) } })
            val hasVideoId = lowerIds.any { id -> videoIdHints.any { id.contains(it) } }
            val hasVideoTab = lowerSelected.any { it == "video" || it == "videos" || it == "watch" }
            if (hasVideoSurface || hasVideoId || hasVideoTab) {
                return BlockVerdict.BlockFeature(
                    appName = rule.appName,
                    packageName = rule.packageName,
                    featureReason = "Video Playback in ${rule.appName}",
                    preferShieldOverBack = hasVideoSurface || hasVideoId
                )
            }
        }

        if (rule.blockAudioPlayback) {
            val hasAudioId = lowerIds.any { id -> audioIdHints.any { id.contains(it) } }
            val hasAudioTab = lowerSelected.any { it == "audio" || it == "music" || it == "podcasts" }
            if (hasAudioId || hasAudioTab) {
                return BlockVerdict.BlockFeature(
                    appName = rule.appName,
                    packageName = rule.packageName,
                    featureReason = "Audio Playback in ${rule.appName}",
                    preferShieldOverBack = hasAudioId
                )
            }
        }

        // 7. Custom User-Defined Blocked Keywords / Screens / URLs (works in ANY app!)
        val customKeywords = rule.keywordList().map { it.lowercase() }
        if (customKeywords.isNotEmpty()) {
            val matchedKeyword = customKeywords.firstOrNull { kw ->
                lowerUrls.any { it.contains(kw) } ||
                    lowerSelected.any { it.contains(kw) } ||
                    lowerTexts.any { text -> text == kw || (text.length <= 40 && text.contains(kw)) }
            }
            if (matchedKeyword != null) {
                return BlockVerdict.BlockFeature(
                    appName = rule.appName,
                    packageName = rule.packageName,
                    featureReason = "Blocked Feature \"$matchedKeyword\""
                )
            }
        }

        return BlockVerdict.Allow
    }
}
