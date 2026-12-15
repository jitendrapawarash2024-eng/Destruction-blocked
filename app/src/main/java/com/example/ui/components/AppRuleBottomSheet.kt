package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppControlRule
import com.example.data.model.BlockMode
import com.example.data.repository.FocusRepository
import com.example.domain.FeaturePresets

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppRuleBottomSheet(
    originalRule: AppControlRule,
    isStrictLocked: Boolean,
    onDismiss: () -> Unit,
    onSave: (AppControlRule) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(originalRule) { mutableStateOf(originalRule) }
    var keywordInput by remember { mutableStateOf("") }

    val presetsForApp = remember(originalRule.packageName) {
        FeaturePresets.presetsForPackage(originalRule.packageName)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = draft.appName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = draft.packageName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isStrictLocked) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Strict Lock active: you can add extra blocks, but active restrictions cannot be turned off until the timer ends.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // Mode Selector
            Text(
                text = "Protection Mode",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val modes = listOf(
                    BlockMode.ALLOW to "Allowed",
                    BlockMode.FEATURE_CONTROL to "Features",
                    BlockMode.FULL_BLOCK to "Full Block"
                )
                modes.forEachIndexed { index, (mode, label) ->
                    val candidate = draft.copy(blockMode = mode)
                    val allowedByLock = !isStrictLocked || FocusRepository.isStrictnessPreserved(originalRule, candidate)
                    SegmentedButton(
                        selected = draft.blockMode == mode,
                        enabled = allowedByLock,
                        onClick = { draft = candidate },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                        modifier = Modifier.testTag("mode_${mode.name.lowercase()}")
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (draft.blockMode == BlockMode.FEATURE_CONTROL) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Text(
                    text = "Universal Media & Entertainment Controls",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Works across any app on your phone (e.g., stop video or audio playback inside file managers, galleries, or players).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FeatureToggleRow(
                    icon = Icons.Outlined.Movie,
                    title = "Block Video Playback & Video Tabs",
                    subtitle = "Stops in-app video players and Videos folders",
                    checked = draft.blockVideoPlayback,
                    enabled = !isStrictLocked || !originalRule.blockVideoPlayback,
                    onCheckedChange = { draft = draft.copy(blockVideoPlayback = it) }
                )

                FeatureToggleRow(
                    icon = Icons.Outlined.AudioFile,
                    title = "Block Audio & Music Clips",
                    subtitle = "Stops audio clip players and Audio/Music sections",
                    checked = draft.blockAudioPlayback,
                    enabled = !isStrictLocked || !originalRule.blockAudioPlayback,
                    onCheckedChange = { draft = draft.copy(blockAudioPlayback = it) }
                )

                FeatureToggleRow(
                    icon = Icons.Outlined.SlowMotionVideo,
                    title = "Block Short-Form Feeds",
                    subtitle = "Detects Shorts, Reels, or Spotlight tabs",
                    checked = draft.blockShortFormFeeds,
                    enabled = !isStrictLocked || !originalRule.blockShortFormFeeds,
                    onCheckedChange = { draft = draft.copy(blockShortFormFeeds = it) }
                )

                if (presetsForApp.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Text(
                        text = "${draft.appName} Feature Controls",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    val activePresets = draft.presetSet()
                    val origPresets = originalRule.presetSet()

                    presetsForApp.forEach { preset ->
                        val isSelected = preset.id in activePresets
                        val lockedOn = isStrictLocked && (preset.id in origPresets)
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = preset.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = isSelected,
                                    enabled = !lockedOn,
                                    onCheckedChange = { checked ->
                                        val next = activePresets.toMutableSet()
                                        if (checked) next.add(preset.id) else next.remove(preset.id)
                                        draft = draft.copy(enabledPresets = next.joinToString(","))
                                    }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Text(
                    text = "Custom Blocked Screens, Tabs & Keywords",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Add any tab title, folder name, or domain inside ${draft.appName} (e.g., Videos, Audio, Games, Reels, Explore).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = keywordInput,
                        onValueChange = { keywordInput = it },
                        singleLine = true,
                        label = { Text("Keyword or URL") },
                        placeholder = { Text("e.g. Videos, Audio, Reels") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_keyword_input")
                    )
                    IconButton(
                        onClick = {
                            val clean = keywordInput.trim().replace(",", "")
                            if (clean.isNotEmpty()) {
                                val next = (draft.keywordList() + clean).distinctBy { it.lowercase() }
                                draft = draft.copy(customBlockedKeywords = next.joinToString(", "))
                                keywordInput = ""
                            }
                        },
                        modifier = Modifier.testTag("add_keyword_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add keyword")
                    }
                }

                // Quick-add keyword suggestions
                val suggestions = listOf("Videos", "Audio", "Shorts", "Reels", "Explore", "Games")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    suggestions.forEach { word ->
                        val alreadyAdded = draft.keywordList().any { it.equals(word, ignoreCase = true) }
                        if (!alreadyAdded) {
                            SuggestionChip(
                                onClick = {
                                    val next = draft.keywordList() + word
                                    draft = draft.copy(customBlockedKeywords = next.joinToString(", "))
                                },
                                label = { Text("+ $word") }
                            )
                        }
                    }
                }

                val currentKeywords = draft.keywordList()
                val originalKeywordsLower = originalRule.keywordList().map { it.lowercase() }.toSet()
                if (currentKeywords.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        currentKeywords.forEach { kw ->
                            val isLockedKw = isStrictLocked && kw.lowercase() in originalKeywordsLower
                            InputChip(
                                selected = true,
                                onClick = {},
                                label = { Text(kw) },
                                trailingIcon = if (!isLockedKw) {
                                    {
                                        IconButton(
                                            onClick = {
                                                val next = currentKeywords.filterNot { it.equals(kw, ignoreCase = true) }
                                                draft = draft.copy(customBlockedKeywords = next.joinToString(", "))
                                            },
                                            modifier = Modifier.size(18.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Remove $kw",
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                } else {
                                    null
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            } else if (draft.blockMode == BlockMode.FULL_BLOCK) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = "${draft.appName} will be completely blocked with the Focus Shield whenever a strict timer or active work schedule is running.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    onSave(draft)
                    onDismiss()
                },
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_app_rule_button")
            ) {
                Text("Save Rule", modifier = Modifier.padding(vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun FeatureToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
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
                enabled = enabled,
                onCheckedChange = onCheckedChange
            )
        }
    }
}
