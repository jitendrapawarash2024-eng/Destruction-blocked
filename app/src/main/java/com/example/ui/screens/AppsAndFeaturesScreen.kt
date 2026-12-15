package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.PlayDisabled
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppControlRule
import com.example.data.model.BlockMode
import com.example.domain.FeaturePresets
import com.example.ui.components.AppRuleBottomSheet
import com.example.ui.viewmodel.AppFilterTab
import com.example.ui.viewmodel.AppsUiState

@Composable
fun AppsAndFeaturesScreen(
    uiState: AppsUiState,
    onSearchChanged: (String) -> Unit,
    onSelectTab: (AppFilterTab) -> Unit,
    onRefreshApps: () -> Unit,
    onQuickToggleYouTubeShorts: () -> Unit,
    onQuickToggleGoogleFilesMedia: () -> Unit,
    onSaveRule: (AppControlRule) -> Unit,
    loadAppIcon: (String) -> Drawable?,
    modifier: Modifier = Modifier
) {
    var editingRule by remember { mutableStateOf<AppControlRule?>(null) }

    val ytShortsGuarded = uiState.youtubeRule?.let {
        it.blockMode == BlockMode.FULL_BLOCK ||
            (it.blockMode == BlockMode.FEATURE_CONTROL &&
                (it.blockShortFormFeeds || FeaturePresets.YT_SHORTS in it.presetSet()))
    } ?: false

    val filesMediaGuarded = uiState.googleFilesRule?.let {
        it.blockMode == BlockMode.FULL_BLOCK ||
            (it.blockMode == BlockMode.FEATURE_CONTROL &&
                (it.blockVideoPlayback || it.blockAudioPlayback ||
                    FeaturePresets.FILES_VIDEOS in it.presetSet() ||
                    FeaturePresets.FILES_AUDIO in it.presetSet()))
    } ?: false

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Apps & Feature Control",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Block any app completely, or block specific features like videos, audio clips, Shorts & URLs inside it.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRefreshApps,
                        modifier = Modifier.testTag("refresh_apps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh installed apps",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Quick Entertainment Shields
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickShieldCard(
                        icon = Icons.Filled.PlayDisabled,
                        title = "YouTube Shorts Blocker",
                        subtitle = "Exits Shorts player & tab while keeping regular videos open",
                        checked = ytShortsGuarded,
                        onCheckedChange = { onQuickToggleYouTubeShorts() },
                        testTag = "quick_toggle_yt_shorts"
                    )
                    QuickShieldCard(
                        icon = Icons.Filled.FolderOff,
                        title = "Google Files Video & Audio Blocker",
                        subtitle = "Stops video playback & audio clips inside Files while keeping docs open",
                        checked = filesMediaGuarded,
                        onCheckedChange = { onQuickToggleGoogleFilesMedia() },
                        testTag = "quick_toggle_files_media"
                    )
                }
            }

            // Search + Category Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChanged,
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChanged("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        placeholder = { Text("Search any installed app...") },
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apps_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppFilterTab.entries.forEach { tab ->
                            FilterChip(
                                selected = uiState.selectedTab == tab,
                                onClick = { onSelectTab(tab) },
                                label = { Text(tab.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }

            if (uiState.filteredRules.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Apps,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No matching apps found",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Try clearing your search or tapping Refresh to scan newly installed apps.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.filteredRules,
                    key = { it.packageName }
                ) { rule ->
                    AppRuleRow(
                        rule = rule,
                        appIcon = loadAppIcon(rule.packageName),
                        onClick = { editingRule = rule }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    editingRule?.let { targetRule ->
        AppRuleBottomSheet(
            originalRule = targetRule,
            isStrictLocked = uiState.isStrictLocked,
            onDismiss = { editingRule = null },
            onSave = onSaveRule
        )
    }
}

@Composable
private fun QuickShieldCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (checked) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            1.dp,
            if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun AppRuleRow(
    rule: AppControlRule,
    appIcon: Drawable?,
    onClick: () -> Unit
) {
    val iconBitmap = remember(rule.packageName, appIcon) {
        appIcon?.toImageBitmap()
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("app_row_${rule.packageName}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = "${rule.appName} icon",
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rule.appName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (rule.blockMode) {
                        BlockMode.FULL_BLOCK -> "Entire app blocked during focus"
                        BlockMode.FEATURE_CONTROL -> buildFeatureSummary(rule)
                        BlockMode.ALLOW -> "Tap to block app or features"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = when (rule.blockMode) {
                    BlockMode.FULL_BLOCK -> MaterialTheme.colorScheme.errorContainer
                    BlockMode.FEATURE_CONTROL -> MaterialTheme.colorScheme.primaryContainer
                    BlockMode.ALLOW -> MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = when (rule.blockMode) {
                            BlockMode.FULL_BLOCK -> Icons.Filled.Block
                            BlockMode.FEATURE_CONTROL -> Icons.Filled.Tune
                            BlockMode.ALLOW -> Icons.Filled.CheckCircle
                        },
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = when (rule.blockMode) {
                            BlockMode.FULL_BLOCK -> MaterialTheme.colorScheme.error
                            BlockMode.FEATURE_CONTROL -> MaterialTheme.colorScheme.primary
                            BlockMode.ALLOW -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = when (rule.blockMode) {
                            BlockMode.FULL_BLOCK -> "Blocked"
                            BlockMode.FEATURE_CONTROL -> "${rule.activeFeatureCount()} Rules"
                            BlockMode.ALLOW -> "Open"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when (rule.blockMode) {
                            BlockMode.FULL_BLOCK -> MaterialTheme.colorScheme.onErrorContainer
                            BlockMode.FEATURE_CONTROL -> MaterialTheme.colorScheme.onPrimaryContainer
                            BlockMode.ALLOW -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

private fun buildFeatureSummary(rule: AppControlRule): String {
    val parts = mutableListOf<String>()
    if (rule.blockVideoPlayback) parts.add("Video")
    if (rule.blockAudioPlayback) parts.add("Audio")
    if (rule.blockShortFormFeeds) parts.add("Shorts/Reels")
    val kwCount = rule.keywordList().size
    if (kwCount > 0) parts.add("$kwCount custom")
    val presetCount = rule.presetSet().size
    if (parts.isEmpty() && presetCount > 0) parts.add("$presetCount presets")
    return if (parts.isEmpty()) "Feature control active" else "Blocking: ${parts.joinToString(", ")}"
}

private fun Drawable.toImageBitmap(): ImageBitmap {
    if (this is BitmapDrawable && bitmap != null) {
        return bitmap.asImageBitmap()
    }
    val w = intrinsicWidth.coerceAtLeast(1).coerceAtMost(128)
    val h = intrinsicHeight.coerceAtLeast(1).coerceAtMost(128)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bmp.asImageBitmap()
}
