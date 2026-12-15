package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.StillworkApp
import com.example.data.local.ActiveTimerState
import com.example.data.model.AppControlRule
import com.example.data.model.BlockMode
import com.example.data.model.WorkSchedule
import com.example.domain.AccessibilityRuleEvaluator
import com.example.domain.BlockVerdict
import com.example.domain.FeaturePresets
import com.example.domain.ScreenSnapshot
import com.example.shield.FocusShieldActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class StillworkAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var rulesByPackage: Map<String, AppControlRule> = emptyMap()

    @Volatile
    private var activeTimer: ActiveTimerState = ActiveTimerState()

    @Volatile
    private var schedules: List<WorkSchedule> = emptyList()

    private var lastBlockedKey: String = ""
    private var lastBlockedTimestampMs: Long = 0L
    private var consecutiveSameFeatureHits: Int = 0

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = application as StillworkApp
        val repo = app.focusRepository

        serviceScope.launch {
            repo.appRulesFlow.collectLatest { rules ->
                rulesByPackage = rules.associateBy { it.packageName }
            }
        }
        serviceScope.launch {
            repo.activeTimerFlow.collectLatest { timer ->
                activeTimer = timer
            }
        }
        serviceScope.launch {
            repo.schedulesFlow.collectLatest { list ->
                schedules = list
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui") return

        val app = application as StillworkApp
        val repo = app.focusRepository
        val nowMs = System.currentTimeMillis()
        val protection = repo.evaluateProtectionStatus(activeTimer, schedules, nowMs)
        if (!protection.isBlockingActive) return

        val rule = rulesByPackage[pkg] ?: return
        if (rule.blockMode == BlockMode.ALLOW) return

        if (rule.blockMode == BlockMode.FULL_BLOCK) {
            if (shouldDebounce("FULL:$pkg", nowMs, 900L)) return
            consecutiveSameFeatureHits = 0
            serviceScope.launch {
                repo.recordBlockedAppAttempt(pkg)
            }
            launchShield(
                appName = rule.appName,
                featureReason = null,
                blockedPackage = pkg,
                lockUntilEpochMs = protection.timerState.endEpochMs.takeIf { protection.timerState.isActive }
                    ?: 0L
            )
            return
        }

        // FEATURE_CONTROL path
        val root = rootInActiveWindow ?: return
        val snapshot = extractSnapshot(pkg, root)
        when (val verdict = AccessibilityRuleEvaluator.evaluate(snapshot, rule, isBlockingActive = true)) {
            is BlockVerdict.Allow -> Unit
            is BlockVerdict.BlockFullApp -> {
                if (shouldDebounce("FULL:$pkg", nowMs, 900L)) return
                serviceScope.launch { repo.recordBlockedAppAttempt(pkg) }
                launchShield(
                    appName = verdict.appName,
                    featureReason = null,
                    blockedPackage = pkg,
                    lockUntilEpochMs = protection.timerState.endEpochMs.takeIf { protection.timerState.isActive }
                        ?: 0L
                )
            }
            is BlockVerdict.BlockFeature -> {
                val hitKey = "FEAT:$pkg:${verdict.featureReason}"
                val withinEscalationWindow = hitKey == lastBlockedKey && (nowMs - lastBlockedTimestampMs) < 3_500L
                if (shouldDebounce(hitKey, nowMs, 1_100L)) return

                consecutiveSameFeatureHits = if (withinEscalationWindow) consecutiveSameFeatureHits + 1 else 1
                serviceScope.launch { repo.recordBlockedFeatureAttempt(pkg) }

                if (verdict.preferShieldOverBack || consecutiveSameFeatureHits >= 2) {
                    launchShield(
                        appName = verdict.appName,
                        featureReason = verdict.featureReason,
                        blockedPackage = pkg,
                        lockUntilEpochMs = protection.timerState.endEpochMs.takeIf { protection.timerState.isActive }
                            ?: 0L
                    )
                } else {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
            }
        }
    }

    private fun shouldDebounce(key: String, nowMs: Long, minIntervalMs: Long): Boolean {
        if (key == lastBlockedKey && (nowMs - lastBlockedTimestampMs) < minIntervalMs) {
            return true
        }
        lastBlockedKey = key
        lastBlockedTimestampMs = nowMs
        return false
    }

    private fun launchShield(
        appName: String,
        featureReason: String?,
        blockedPackage: String,
        lockUntilEpochMs: Long
    ) {
        val intent = FocusShieldActivity.createIntent(
            context = this,
            appName = appName,
            featureReason = featureReason,
            blockedPackage = blockedPackage,
            lockUntilEpochMs = lockUntilEpochMs
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }

    private fun extractSnapshot(pkg: String, root: AccessibilityNodeInfo): ScreenSnapshot {
        val viewIds = mutableListOf<String>()
        val texts = mutableListOf<String>()
        val selectedLabels = mutableListOf<String>()
        val classNames = mutableListOf<String>()
        val urlBarTexts = mutableListOf<String>()
        var hasSeekBar = false
        val isBrowser = pkg in FeaturePresets.browserPackages

        val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        stack.add(root to 0)
        var visited = 0

        while (stack.isNotEmpty() && visited < 160) {
            val (node, depth) = stack.removeLast()
            visited++

            val id = node.viewIdResourceName
            if (!id.isNullOrBlank()) {
                viewIds.add(id)
                if (isBrowser && (id.contains("url_bar") || id.contains("location_bar") || id.contains("omnibox"))) {
                    node.text?.toString()?.takeIf { it.isNotBlank() }?.let { urlBarTexts.add(it) }
                }
            }

            val cls = node.className?.toString()
            if (!cls.isNullOrBlank()) {
                classNames.add(cls)
                if (cls.contains("SeekBar", ignoreCase = true)) {
                    hasSeekBar = true
                }
            }

            val text = node.text?.toString()?.trim()
            val desc = node.contentDescription?.toString()?.trim()
            if (!text.isNullOrBlank() && text.length <= 120) {
                texts.add(text)
            }
            if (!desc.isNullOrBlank() && desc.length <= 120) {
                texts.add(desc)
            }

            if (node.isSelected) {
                if (!text.isNullOrBlank()) selectedLabels.add(text)
                if (!desc.isNullOrBlank()) selectedLabels.add(desc)
            }

            if (depth < 14) {
                val count = node.childCount.coerceAtMost(24)
                for (i in 0 until count) {
                    val child = node.getChild(i) ?: continue
                    stack.add(child to (depth + 1))
                }
            }

            if (node !== root && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                @Suppress("DEPRECATION")
                node.recycle()
            }
        }

        return ScreenSnapshot(
            packageName = pkg,
            viewIds = viewIds,
            texts = texts,
            selectedLabels = selectedLabels,
            classNames = classNames,
            urlBarTexts = urlBarTexts,
            hasSeekBar = hasSeekBar
        )
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
