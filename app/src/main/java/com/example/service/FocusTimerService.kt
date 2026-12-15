package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.StillworkApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FocusTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()
        val initialNotification = buildTimerNotification(
            title = getString(R.string.focus_strict_active_badge),
            subtitle = "Strict focus protection active"
        )
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            initialNotification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
        )

        startCountdownLoop()
        return START_STICKY
    }

    private fun startCountdownLoop() {
        tickerJob?.cancel()
        val app = application as StillworkApp
        val prefs = app.focusPreferences
        val repo = app.focusRepository
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())

        tickerJob = serviceScope.launch {
            while (isActive) {
                val state = prefs.activeTimerFlow.first()
                val now = System.currentTimeMillis()
                val remainingMs = state.remainingMs(now)

                if (!state.isActive || remainingMs <= 0L) {
                    val completed = repo.completeTimerIfExpired(now)
                    if (completed) {
                        postCompletionNotification(state.sessionLabel, state.durationMinutes)
                    }
                    stopSelf()
                    break
                }

                val formattedRemaining = formatDuration(remainingMs)
                val endClock = timeFmt.format(Date(state.endEpochMs))
                val notification = buildTimerNotification(
                    title = "${state.sessionLabel} • $formattedRemaining",
                    subtitle = "Unbreakable lock until $endClock"
                )
                nm.notify(NOTIFICATION_ID, notification)
                delay(1_000L)
            }
        }
    }

    private fun buildTimerNotification(title: String, subtitle: String): Notification {
        val tapIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun postCompletionNotification(sessionLabel: String, minutes: Int) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val doneNotification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Focus session complete")
            .setContentText("$sessionLabel ($minutes min) finished. Distraction blocks unlocked.")
            .setAutoCancel(true)
            .build()
        nm.notify(COMPLETION_NOTIFICATION_ID, doneNotification)
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Focus Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows active unbreakable strict focus countdown"
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        tickerJob?.cancel()
        serviceScope.cancel()
    }

    companion object {
        private const val CHANNEL_ID = "stillwork_focus_timer"
        private const val NOTIFICATION_ID = 4101
        private const val COMPLETION_NOTIFICATION_ID = 4102

        fun start(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun formatDuration(ms: Long): String {
            val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0) {
                "%d:%02d:%02d".format(hours, minutes, seconds)
            } else {
                "%02d:%02d".format(minutes, seconds)
            }
        }
    }
}
