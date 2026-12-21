package com.noir.pomodoro.timer

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.noir.pomodoro.MainActivity

class FeedbackHelper(private val context: Context) {

    init {
        createNotificationChannel()
    }

    fun notifyPhaseTransition(transition: PhaseTransition, soundEnabled: Boolean) {
        triggerHaptic()
        if (soundEnabled) {
            playGentleTone(isBreakStarting = transition == PhaseTransition.WORK_COMPLETED)
        }
        postNotificationIfPermitted(transition)
    }

    private fun triggerHaptic() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 70, 90, 90), -1)
            )
        }
    }

    private fun playGentleTone(isBreakStarting: Boolean) {
        runCatching {
            val tone = if (isBreakStarting) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_ACK
            val generator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
            generator.startTone(tone, 260)
            // Release after tone completes off the main thread
            Thread {
                runCatching { Thread.sleep(400) }
                runCatching { generator.release() }
            }.start()
        }
    }

    private fun postNotificationIfPermitted(transition: PhaseTransition) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val (title, text) = when (transition) {
            PhaseTransition.WORK_COMPLETED ->
                "Focus session complete" to "20 minutes saved. Starting your 10-minute break."
            PhaseTransition.BREAK_COMPLETED ->
                "Break complete" to "Starting your next 20-minute focus session."
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pomodoro Cycle Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts when 20-minute focus and 10-minute break phases switch automatically."
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "noir_pomodoro_cycles"
        private const val NOTIFICATION_ID = 2010
    }
}
