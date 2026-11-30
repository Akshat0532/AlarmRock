package com.alarmrock.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.PendingIntent
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.Vibrator
import android.util.Log
import androidx.core.app.NotificationCompat

class AlarmPlaybackService : Service() {
    companion object {
        const val ACTION_STOP = "com.alarmrock.alarm.STOP_PLAYBACK"
        private const val NOTIFICATION_ID = 101
        private const val CHANNEL_ID = "wake_lock_alarm"
        private const val TAG = "AlarmPlaybackService"
    }

    private var mediaPlayer: android.media.MediaPlayer? = null
    private var vibrator: Vibrator? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopPlayback()
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        val alarmId = intent?.getLongExtra("alarm_id", -1L) ?: -1L
        if (alarmId <= 0L) {
            Log.e(TAG, "Cannot start alarm playback without a valid alarm ID")
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        try {
            startForeground(
                NOTIFICATION_ID,
                buildNotification(
                    alarmId,
                    intent?.getStringExtra("alarm_label")
                        ?.takeIf(String::isNotBlank)
                        ?: "Wake-up challenge"
                )
            )
        } catch (exception: SecurityException) {
            Log.e(TAG, "Unable to start alarm foreground service", exception)
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        if (mediaPlayer?.isPlaying == true) {
            return START_NOT_STICKY
        }

        val ringtone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        if (ringtone == null) {
            Log.e(TAG, "No default alarm ringtone is available")
            stopPlayback()
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        try {
            mediaPlayer?.release()
            mediaPlayer = android.media.MediaPlayer().apply {
                setAudioStreamType(android.media.AudioManager.STREAM_ALARM)
                setDataSource(applicationContext, ringtone)
                isLooping = true
                prepare()
                start()
            }
            vibrator = getSystemService(Vibrator::class.java)
            if (vibrator?.hasVibrator() == true) {
                vibrator?.vibrate(longArrayOf(0L, 500L, 250L), 0)
            }
        } catch (exception: IllegalArgumentException) {
            Log.e(TAG, "Invalid alarm playback configuration", exception)
            stopPlayback()
            stopSelfResult(startId)
        } catch (exception: java.io.IOException) {
            Log.e(TAG, "Unable to load alarm ringtone", exception)
            stopPlayback()
            stopSelfResult(startId)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopPlayback()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopPlayback() {
        vibrator?.cancel()
        vibrator = null
        mediaPlayer?.let { player ->
            if (player.isPlaying) {
                player.stop()
            }
            player.reset()
            player.release()
        }
        mediaPlayer = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "WakeLock Alarm",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alarm playback"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(alarmId: Long, alarmLabel: String): Notification {
        val activityIntent = Intent(this, AlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("alarm_id", alarmId)
        }
        val activityPendingIntent = PendingIntent.getActivity(
            this,
            alarmId.toInt(),
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(alarmLabel)
            .setContentText("Tap to open the wake-up challenge")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(activityPendingIntent)
            .setFullScreenIntent(activityPendingIntent, true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .build()
    }
}
