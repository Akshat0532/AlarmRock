package com.alarmrock.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.Vibrator
import android.util.Log
import androidx.core.app.NotificationCompat
import com.alarmrock.R

class AlarmPlaybackService : Service() {
    companion object {
        const val ACTION_STOP = "com.alarmrock.alarm.STOP_PLAYBACK"
        private const val NOTIFICATION_ID = 101
        private const val TAG = "AlarmPlaybackService"
    }

    private var mediaPlayer: android.media.MediaPlayer? = null
    private var vibrator: Vibrator? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        try {
            startForeground(NOTIFICATION_ID, buildNotification())
        } catch (exception: SecurityException) {
            Log.e(TAG, "Unable to start alarm foreground service", exception)
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopPlayback()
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
                "wake_lock_alarm",
                "WakeLock Alarm",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alarm playback"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, "wake_lock_alarm")
            .setContentTitle("WakeLock")
            .setContentText("Wake-up challenge is active")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
    }
}
