package com.alarmrock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.alarmrock.data.WakeLockDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "BootReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val database = WakeLockDatabase.getInstance(context)
            val scheduler = AlarmScheduler(context)
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    database.alarmDao().getEnabledAlarms().forEach { alarm ->
                        try {
                            scheduler.scheduleAlarm(alarm)
                        } catch (exception: RuntimeException) {
                            Log.e(TAG, "Unable to restore alarm ${alarm.id}", exception)
                        }
                    }
                } catch (exception: RuntimeException) {
                    Log.e(TAG, "Unable to restore alarms", exception)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
