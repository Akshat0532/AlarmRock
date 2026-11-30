package com.alarmrock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import android.util.Log
import com.alarmrock.data.WakeLockDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "AlarmReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra("alarm_id", -1L)
        if (alarmId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = WakeLockDatabase.getInstance(context)
                val alarm = database.alarmDao().getById(alarmId)
                if (alarm == null || !alarm.enabled) return@launch

                ContextCompat.startForegroundService(
                    context,
                    Intent(context, AlarmPlaybackService::class.java)
                        .putExtra("alarm_id", alarmId)
                        .putExtra("alarm_label", alarm.label)
                )
                if (alarm.repeatDays.isNotBlank()) {
                    AlarmScheduler(context).scheduleAlarm(alarm)
                } else {
                    database.alarmDao().update(alarm.copy(enabled = false))
                }
            } catch (exception: RuntimeException) {
                Log.e(TAG, "Unable to handle alarm $alarmId", exception)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
