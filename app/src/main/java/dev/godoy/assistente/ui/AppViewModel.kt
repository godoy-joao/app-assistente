package dev.godoy.assistente.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.godoy.assistente.data.AlarmEntity
import dev.godoy.assistente.data.ChainEntity
import dev.godoy.assistente.data.ChainStepEntity
import dev.godoy.assistente.data.TaskEntity
import dev.godoy.assistente.repository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = app.repository

    val tasks = repo.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val alarms = repo.alarms.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val chains = repo.chains.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveTask(task: TaskEntity) = viewModelScope.launch { repo.saveTask(task) }
    fun deleteTask(task: TaskEntity) = viewModelScope.launch { repo.deleteTask(task) }
    fun setTaskDone(id: Long, done: Boolean) = viewModelScope.launch { repo.setTaskDone(id, done) }

    fun saveAlarm(alarm: AlarmEntity) = viewModelScope.launch { repo.saveAlarm(alarm) }
    fun deleteAlarm(alarm: AlarmEntity) = viewModelScope.launch { repo.deleteAlarm(alarm) }
    fun setAlarmEnabled(id: Long, enabled: Boolean) = viewModelScope.launch { repo.setAlarmEnabled(id, enabled) }

    fun saveChain(chain: ChainEntity, steps: List<ChainStepEntity>) =
        viewModelScope.launch { repo.saveChain(chain, steps) }
    fun deleteChain(chain: ChainEntity) = viewModelScope.launch { repo.deleteChain(chain) }
    fun startChain(id: Long) = viewModelScope.launch { repo.startChain(id) }
    fun completeChainStep(id: Long) = viewModelScope.launch { repo.completeChainStep(id) }
    fun stopChain(id: Long) = viewModelScope.launch { repo.stopChain(id) }
}
