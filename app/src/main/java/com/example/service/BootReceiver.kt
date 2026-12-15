package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.StillworkApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val app = context.applicationContext as StillworkApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val state = app.focusPreferences.activeTimerFlow.first()
                if (state.isStillLocked()) {
                    runCatching { FocusTimerService.start(context) }
                } else {
                    app.focusRepository.completeTimerIfExpired()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
