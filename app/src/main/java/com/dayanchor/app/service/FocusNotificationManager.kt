package com.dayanchor.app.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.dayanchor.app.MainActivity
import com.dayanchor.app.R
import com.dayanchor.app.domain.policy.FocusMode
import com.dayanchor.app.domain.policy.FocusSession
import com.dayanchor.app.domain.policy.FocusSessionState
import com.dayanchor.app.domain.policy.PomodoroPhase
import java.util.Locale

/**
 * F09: Ongoing timer notification and phase completion alerts with deep links back into Active Focus.
 */
class FocusNotificationManager(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        ensureChannels()
    }

    private fun ensureChannels() {
        val ongoingChannel = NotificationChannel(
            CHANNEL_ONGOING,
            "Active Focus Timer",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shows the running or paused DayAnchor focus timer."
            setShowBadge(false)
        }
        val alertChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Focus & Break Alerts",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Notifies when a focus session or Pomodoro round finishes."
        }
        notificationManager.createNotificationChannel(ongoingChannel)
        notificationManager.createNotificationChannel(alertChannel)
    }

    fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun updateOngoingTimer(session: FocusSession) {
        if (!hasNotificationPermission()) return
        if (session.state != FocusSessionState.RUNNING && session.state != FocusSessionState.PAUSED) {
            cancelOngoingTimer()
            return
        }

        val timeText = if (session.mode == FocusMode.STOPWATCH) {
            formatMmSs(session.elapsedSec)
        } else {
            formatMmSs((session.plannedDurationSec - session.elapsedSec).coerceAtLeast(0))
        }

        val phaseLabel = when {
            session.state == FocusSessionState.PAUSED -> "Paused"
            session.mode == FocusMode.POMODORO -> when (session.pomodoroPhase) {
                PomodoroPhase.FOCUS -> "Round ${session.currentRound} · Focus"
                PomodoroPhase.SHORT_BREAK -> "Short break"
                PomodoroPhase.LONG_BREAK -> "Long break"
            }
            session.mode == FocusMode.STOPWATCH -> "Stopwatch"
            else -> "Focusing"
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_ACTIVE_FOCUS, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("$phaseLabel · $timeText")
            .setContentText(session.subjectTag ?: "General Study")
            .setOngoing(session.state == FocusSessionState.RUNNING)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(contentIntent)
            .build()

        postNotification(NOTIFICATION_ID_ONGOING, notification)
    }

    fun notifyPhaseCompleted(title: String, body: String) {
        if (!hasNotificationPermission()) return
        val contentIntent = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        postNotification(NOTIFICATION_ID_ALERT, notification)
    }

    private fun postNotification(id: Int, notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently; ignore safely.
        }
    }

    fun cancelOngoingTimer() {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_ONGOING)
    }

    private fun formatMmSs(totalSeconds: Int): String {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    companion object {
        const val CHANNEL_ONGOING = "dayanchor_focus_timer"
        const val CHANNEL_ALERTS = "dayanchor_focus_alerts"
        const val NOTIFICATION_ID_ONGOING = 1001
        const val NOTIFICATION_ID_ALERT = 1002
        const val EXTRA_OPEN_ACTIVE_FOCUS = "extra_open_active_focus"
    }
}

