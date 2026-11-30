package com.alarmrock.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.alarmrock.alarm.AlarmScheduler
import com.alarmrock.alarm.AlarmScheduling
import com.alarmrock.data.AlarmEntity
import com.alarmrock.data.AlarmDao
import com.alarmrock.data.WakeLockDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AlarmViewModel(
    application: Application,
    private val dao: AlarmDao = WakeLockDatabase.getInstance(application).alarmDao(),
    private val scheduler: AlarmScheduling = AlarmScheduler(application)
) : AndroidViewModel(application) {
    private val _alarms = MutableStateFlow<List<AlarmEntity>>(emptyList())
    val alarms: StateFlow<List<AlarmEntity>> = _alarms.asStateFlow()
    private val _operationError = MutableStateFlow<String?>(null)
    val operationError: StateFlow<String?> = _operationError.asStateFlow()
    private val _exactAlarmAccessRequired = MutableStateFlow(false)
    val exactAlarmAccessRequired: StateFlow<Boolean> = _exactAlarmAccessRequired.asStateFlow()
    private val pendingExactAlarmIds = mutableSetOf<Long>()

    init {
        viewModelScope.launch {
            dao.getAll().collect { _alarms.value = it }
        }
    }

    fun saveAlarm(alarm: AlarmEntity) = viewModelScope.launch {
        _operationError.value = null
        _exactAlarmAccessRequired.value = false
        if (alarm.id == 0L) {
            val id = dao.insert(alarm)
            val persistedAlarm = alarm.copy(id = id)
            if (persistedAlarm.enabled) {
                if (!schedule(persistedAlarm)) {
                    dao.update(persistedAlarm.copy(enabled = false))
                }
            }
        } else {
            scheduler.cancelAlarm(alarm.id)
            dao.update(alarm)
            if (alarm.enabled && !schedule(alarm)) {
                dao.update(alarm.copy(enabled = false))
            }
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) = viewModelScope.launch {
        _operationError.value = null
        _exactAlarmAccessRequired.value = false
        pendingExactAlarmIds.remove(alarm.id)
        scheduler.cancelAlarm(alarm.id)
        dao.delete(alarm)
    }

    fun toggleAlarm(alarm: AlarmEntity) = viewModelScope.launch {
        _operationError.value = null
        _exactAlarmAccessRequired.value = false
        val updatedAlarm = alarm.copy(enabled = !alarm.enabled)
        if (updatedAlarm.enabled) {
            dao.update(updatedAlarm)
            if (!schedule(updatedAlarm)) {
                dao.update(alarm)
            }
        } else {
            scheduler.cancelAlarm(alarm.id)
            dao.update(updatedAlarm)
        }
    }

    fun onExactAlarmPermissionResult(granted: Boolean) {
        if (!granted) {
            _exactAlarmAccessRequired.value = true
            _operationError.value = "Exact alarm access is still required to schedule this alarm."
            return
        }

        _exactAlarmAccessRequired.value = false
        _operationError.value = null
        val pendingIds = pendingExactAlarmIds.toList()
        pendingExactAlarmIds.clear()
        viewModelScope.launch {
            pendingIds.forEach { id ->
                val alarm = dao.getById(id) ?: return@forEach
                val enabledAlarm = alarm.copy(enabled = true)
                dao.update(enabledAlarm)
                if (!schedule(enabledAlarm)) {
                    dao.update(alarm)
                }
            }
        }
    }

    private fun schedule(alarm: AlarmEntity): Boolean {
        try {
            scheduler.scheduleAlarm(alarm)
            pendingExactAlarmIds.remove(alarm.id)
            return true
        } catch (exception: SecurityException) {
            pendingExactAlarmIds.add(alarm.id)
            _exactAlarmAccessRequired.value = true
            _operationError.value = exception.message ?: "Exact alarm permission is required"
        } catch (exception: RuntimeException) {
            _operationError.value = exception.message ?: "Unable to schedule alarm"
        }
        return false
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return AlarmViewModel(application) as T
        }
    }
}
