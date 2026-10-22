package com.alarmrock.alarm

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.lifecycle.lifecycleScope
import com.alarmrock.data.WakeLockDatabase
import com.alarmrock.domain.ChallengeConfiguration
import com.alarmrock.ui.ActiveAlarmScreen
import kotlinx.coroutines.launch

class AlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val alarmId = intent.getLongExtra("alarm_id", -1L)
        if (alarmId <= 0L) {
            stopPlaybackAndFinish()
            return
        }

        lifecycleScope.launch {
            val alarm = WakeLockDatabase.getInstance(applicationContext).alarmDao().getById(alarmId)
            if (alarm == null || !alarm.enabled) {
                stopPlaybackAndFinish()
                return@launch
            }
            val configuration = ChallengeConfiguration.from(alarm)
            setContent {
                MaterialTheme {
                    ActiveAlarmScreen(
                        alarmId = alarm.id,
                        challengeType = configuration.type.name,
                        challengeCount = configuration.count,
                        difficulty = configuration.difficulty.name,
                        onComplete = {
                            startService(Intent(this@AlarmActivity, AlarmPlaybackService::class.java).apply {
                                action = AlarmPlaybackService.ACTION_STOP
                            })
                            finish()
                        }
                    )
                }
            }
        }
    }

    private fun stopPlaybackAndFinish() {
        startService(Intent(this, AlarmPlaybackService::class.java).apply {
            action = AlarmPlaybackService.ACTION_STOP
        })
        finish()
    }
}
