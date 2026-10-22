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
                    Intent(context, AlarmPlaybackService::class.java).putExtra("alarm_id", alarmId)
                )
                context.startActivity(Intent(context, AlarmActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra("alarm_id", alarmId)
                })
                if (alarm.repeatDays.isNotBlank()) {
                    AlarmScheduler(context).scheduleAlarm(alarm)
                }
            } catch (exception: RuntimeException) {
                Log.e(TAG, "Unable to handle alarm $alarmId", exception)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
