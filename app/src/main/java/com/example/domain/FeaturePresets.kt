package com.example.domain

import com.example.data.model.AppCategory
import com.example.data.model.AppControlRule
import com.example.data.model.BlockMode

data class FeaturePresetDefinition(
    val id: String,
    val title: String,
    val description: String,
    val targetPackages: Set<String>
)

object FeaturePresets {
    const val YT_SHORTS = "yt_shorts"
    const val YT_HOME_FEED = "yt_home_feed"
    const val YT_COMMENTS = "yt_comments"

    const val FILES_VIDEOS = "files_videos"
    const val FILES_AUDIO = "files_audio"
    const val FILES_BROWSE_MEDIA = "files_browse_media"

    const val IG_REELS = "ig_reels"
    const val IG_EXPLORE = "ig_explore"
    const val IG_STORIES = "ig_stories"

    const val WA_UPDATES = "wa_updates"

    const val FB_REELS_WATCH = "fb_reels_watch"
    const val FB_MARKETPLACE = "fb_marketplace"

    const val X_FOR_YOU = "x_for_you"

    const val REDDIT_POPULAR = "reddit_popular"

    const val BROWSER_SHORTS_URLS = "browser_shorts_urls"
    const val BROWSER_SOCIAL_URLS = "browser_social_urls"
    const val BROWSER_STREAMING_URLS = "browser_streaming_urls"

    const val PKG_YOUTUBE = "com.google.android.youtube"
    const val PKG_GOOGLE_FILES = "com.google.android.apps.nbu.files"
    const val PKG_INSTAGRAM = "com.instagram.android"
    const val PKG_WHATSAPP = "com.whatsapp"
    const val PKG_WHATSAPP_BUSINESS = "com.whatsapp.w4b"
    const val PKG_FACEBOOK = "com.facebook.katana"
    const val PKG_X = "com.twitter.android"
    const val PKG_REDDIT = "com.reddit.frontpage"

    val browserPackages = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.brave.browser",
        "org.mozilla.firefox",
        "com.sec.android.app.sbrowser",
        "com.microsoft.emmx",
        "com.opera.browser"
    )

    val socialPackages = setOf(
        PKG_INSTAGRAM,
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        PKG_FACEBOOK,
        PKG_X,
        PKG_REDDIT,
        "com.snapchat.android",
        "com.instagram.barcelona",
        "com.pinterest",
        "com.linkedin.android"
    )

    val mediaPackages = setOf(
        PKG_YOUTUBE,
        "com.google.android.apps.youtube.music",
        "com.spotify.music",
        "com.netflix.mediaclient",
        "com.amazon.avod.thirdpartyclient",
        "tv.twitch.android.app",
        "com.google.android.videos",
        "com.mxtech.videoplayer.ad"
    )

    val utilityMediaPackages = setOf(
        PKG_GOOGLE_FILES,
        "com.google.android.apps.photos",
        "com.sec.android.app.myfiles",
        "com.mi.android.globalFileexplorer"
    )

    val allPresets: List<FeaturePresetDefinition> = listOf(
        FeaturePresetDefinition(
            id = YT_SHORTS,
            title = "Block YouTube Shorts",
            description = "Exits the Shorts player and Shorts tab while keeping long-form videos usable.",
            targetPackages = setOf(PKG_YOUTUBE)
        ),
        FeaturePresetDefinition(
            id = YT_HOME_FEED,
            title = "Block Home & Trending Feed",
            description = "Keeps search and direct links open while blocking algorithmic feed scrolling.",
            targetPackages = setOf(PKG_YOUTUBE)
        ),
        FeaturePresetDefinition(
            id = YT_COMMENTS,
            title = "Block Comments Section",
            description = "Prevents distraction from comment threads below videos.",
            targetPackages = setOf(PKG_YOUTUBE)
        ),
        FeaturePresetDefinition(
            id = FILES_VIDEOS,
            title = "Block Videos & Video Player",
            description = "Stops video playback and blocks opening the Videos section in Google Files.",
            targetPackages = setOf(PKG_GOOGLE_FILES)
        ),
        FeaturePresetDefinition(
            id = FILES_AUDIO,
            title = "Block Audio & Music Clips",
            description = "Stops audio clip playback and blocks opening the Audio section in Google Files.",
            targetPackages = setOf(PKG_GOOGLE_FILES)
        ),
        FeaturePresetDefinition(
            id = FILES_BROWSE_MEDIA,
            title = "Block Images & Media Browse",
            description = "Restricts media browsing folders while keeping Documents and Downloads open.",
            targetPackages = setOf(PKG_GOOGLE_FILES)
        ),
        FeaturePresetDefinition(
            id = IG_REELS,
            title = "Block Instagram Reels",
            description = "Automatically exits the Reels tab and Reels player.",
            targetPackages = setOf(PKG_INSTAGRAM)
        ),
        FeaturePresetDefinition(
            id = IG_EXPLORE,
            title = "Block Explore & Search",
            description = "Keeps DMs accessible while blocking the Explore discovery grid.",
            targetPackages = setOf(PKG_INSTAGRAM)
        ),
        FeaturePresetDefinition(
            id = IG_STORIES,
            title = "Block Stories Viewer",
            description = "Exits story playback inside Instagram.",
            targetPackages = setOf(PKG_INSTAGRAM)
        ),
        FeaturePresetDefinition(
            id = WA_UPDATES,
            title = "Block Status & Channels",
            description = "Blocks the Updates/Status/Channels tab while keeping work chats open.",
            targetPackages = setOf(PKG_WHATSAPP, PKG_WHATSAPP_BUSINESS)
        ),
        FeaturePresetDefinition(
            id = FB_REELS_WATCH,
            title = "Block Facebook Reels & Watch",
            description = "Exits short videos and Watch feeds inside Facebook.",
            targetPackages = setOf(PKG_FACEBOOK)
        ),
        FeaturePresetDefinition(
            id = FB_MARKETPLACE,
            title = "Block Marketplace",
            description = "Prevents browsing Marketplace listings during work hours.",
            targetPackages = setOf(PKG_FACEBOOK)
        ),
        FeaturePresetDefinition(
            id = X_FOR_YOU,
            title = "Block For You & Explore",
            description = "Exits algorithmic feeds and trending tabs inside X.",
            targetPackages = setOf(PKG_X)
        ),
        FeaturePresetDefinition(
            id = REDDIT_POPULAR,
            title = "Block Popular & Watch Feeds",
            description = "Blocks infinite Popular and video feeds inside Reddit.",
            targetPackages = setOf(PKG_REDDIT)
        ),
        FeaturePresetDefinition(
            id = BROWSER_SHORTS_URLS,
            title = "Block YouTube Shorts URLs",
            description = "Blocks youtube.com/shorts in browser tabs.",
            targetPackages = browserPackages
        ),
        FeaturePresetDefinition(
            id = BROWSER_SOCIAL_URLS,
            title = "Block Social Media Sites",
            description = "Blocks Instagram, TikTok, Facebook, X, and Reddit in browser tabs.",
            targetPackages = browserPackages
        ),
        FeaturePresetDefinition(
            id = BROWSER_STREAMING_URLS,
            title = "Block Entertainment & Streaming Sites",
            description = "Blocks Netflix, Prime Video, Twitch, and Hotstar in browser tabs.",
            targetPackages = browserPackages
        )
    )

    fun presetsForPackage(packageName: String): List<FeaturePresetDefinition> =
        allPresets.filter { packageName in it.targetPackages }

    fun categorizePackage(packageName: String): AppCategory = when {
        packageName in socialPackages -> AppCategory.SOCIAL
        packageName in mediaPackages -> AppCategory.MEDIA
        packageName in browserPackages -> AppCategory.BROWSER
        packageName in utilityMediaPackages -> AppCategory.UTILITY
        else -> AppCategory.OTHER
    }

    fun defaultRuleForPackage(packageName: String, appName: String): AppControlRule {
        return when (packageName) {
            PKG_YOUTUBE -> AppControlRule(
                packageName = packageName,
                appName = appName,
                category = AppCategory.MEDIA,
                blockMode = BlockMode.FEATURE_CONTROL,
                blockShortFormFeeds = true,
                enabledPresets = YT_SHORTS
            )
            PKG_GOOGLE_FILES -> AppControlRule(
                packageName = packageName,
                appName = appName,
                category = AppCategory.UTILITY,
                blockMode = BlockMode.FEATURE_CONTROL,
                blockVideoPlayback = true,
                blockAudioPlayback = true,
                enabledPresets = "$FILES_VIDEOS,$FILES_AUDIO"
            )
            in socialPackages -> AppControlRule(
                packageName = packageName,
                appName = appName,
                category = AppCategory.SOCIAL,
                blockMode = BlockMode.FULL_BLOCK
            )
            in browserPackages -> AppControlRule(
                packageName = packageName,
                appName = appName,
                category = AppCategory.BROWSER,
                blockMode = BlockMode.FEATURE_CONTROL,
                blockShortFormFeeds = true,
                enabledPresets = "$BROWSER_SHORTS_URLS,$BROWSER_SOCIAL_URLS"
            )
            else -> AppControlRule(
                packageName = packageName,
                appName = appName,
                category = categorizePackage(packageName),
                blockMode = BlockMode.ALLOW
            )
        }
    }
}
