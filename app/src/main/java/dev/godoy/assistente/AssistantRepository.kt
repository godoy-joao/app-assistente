package dev.godoy.assistente

import android.content.Context
import dev.godoy.assistente.data.AlarmEntity
import dev.godoy.assistente.data.AppDatabase
import dev.godoy.assistente.data.ChainEntity
import dev.godoy.assistente.data.ChainStepEntity
import dev.godoy.assistente.data.Repeat
import dev.godoy.assistente.data.TaskEntity
import dev.godoy.assistente.data.orderedSteps
import dev.godoy.assistente.notifications.Notifications
import dev.godoy.assistente.scheduling.Scheduler
import dev.godoy.assistente.scheduling.TimeCalc

/**
 * Toda a regra de negócio fica aqui: grava no banco e (re)agenda no AlarmManager.
 * Usado tanto pela UI quanto pelos BroadcastReceivers.
 */
class AssistantRepository(private val context: Context, db: AppDatabase) {

    private val taskDao = db.taskDao()
    private val alarmDao = db.alarmDao()
    private val chainDao = db.chainDao()
    private val scheduler = Scheduler(context)

    val tasks = taskDao.observeAll()
    val alarms = alarmDao.observeAll()
    val chains = chainDao.observeAll()

    private fun now() = System.currentTimeMillis()

    // ---------- Tarefas ----------

    suspend fun saveTask(task: TaskEntity): Long {
        val id = if (task.id == 0L) taskDao.insert(task) else {
            taskDao.update(task)
            task.id
        }
        scheduleTask(task.copy(id = id))
        return id
    }

    private fun scheduleTask(task: TaskEntity) {
        scheduler.cancelTask(task.id)
        val due = task.dueAt
        if (!task.done && due != null && due > now()) scheduler.scheduleTask(task.id, due)
    }

    suspend fun deleteTask(task: TaskEntity) {
        scheduler.cancelTask(task.id)
        Notifications.cancel(context, Notifications.taskId(task.id))
        taskDao.delete(task)
    }

    /** Pela lista: marcar uma tarefa recorrente avança para a próxima ocorrência. */
    suspend fun setTaskDone(id: Long, done: Boolean) {
        val task = taskDao.get(id) ?: return
        Notifications.cancel(context, Notifications.taskId(id))
        val due = task.dueAt
        if (done && task.repeat != Repeat.NONE && due != null) {
            saveTask(task.copy(dueAt = TimeCalc.nextOccurrence(due, task.repeat, now())))
        } else {
            saveTask(task.copy(done = done))
        }
    }

    suspend fun onTaskReminderFired(id: Long) {
        val task = taskDao.get(id) ?: return
        if (task.done) return
        Notifications.showTask(context, task)
        val due = task.dueAt
        if (task.repeat != Repeat.NONE && due != null) {
            saveTask(task.copy(dueAt = TimeCalc.nextOccurrence(due, task.repeat, now())))
        }
    }

    /** Botão "Concluir" da notificação. Recorrentes já foram avançadas no disparo. */
    suspend fun completeTaskFromNotification(id: Long) {
        Notifications.cancel(context, Notifications.taskId(id))
        val task = taskDao.get(id) ?: return
        if (task.repeat == Repeat.NONE) saveTask(task.copy(done = true))
    }

    // ---------- Correntes ----------

    suspend fun saveChain(chain: ChainEntity, steps: List<ChainStepEntity>) {
        // Editar uma corrente em andamento a reinicia (para), para evitar estados inconsistentes.
        if (chain.id != 0L) stopChain(chain.id)
        chainDao.replace(chain.copy(currentStep = -1, nextAt = null), steps)
    }

    suspend fun deleteChain(chain: ChainEntity) {
        stopChain(chain.id)
        chainDao.deleteChain(chain)
    }

    suspend fun startChain(id: Long) {
        val cw = chainDao.get(id) ?: return
        val steps = cw.orderedSteps()
        if (steps.isEmpty()) return
        stopChain(id)
        activateStep(cw.chain, 0, steps)
    }

    private suspend fun activateStep(chain: ChainEntity, index: Int, steps: List<ChainStepEntity>) {
        val step = steps[index]
        if (step.delayMinutes <= 0) {
            chainDao.updateChain(chain.copy(currentStep = index, nextAt = null))
            Notifications.showChainStep(context, chain, index, step, steps.size)
        } else {
            val at = now() + step.delayMinutes * 60_000L
            chainDao.updateChain(chain.copy(currentStep = index, nextAt = at))
            scheduler.scheduleChain(chain.id, at)
        }
    }

    suspend fun onChainStepFired(id: Long) {
        val cw = chainDao.get(id) ?: return
        val chain = cw.chain
        val steps = cw.orderedSteps()
        if (!chain.isRunning || chain.currentStep >= steps.size) return
        chainDao.updateChain(chain.copy(nextAt = null))
        Notifications.showChainStep(context, chain, chain.currentStep, steps[chain.currentStep], steps.size)
    }

    /** Conclui o passo atual e agenda o próximo. Ignorado se o passo ainda está em espera. */
    suspend fun completeChainStep(id: Long) {
        val cw = chainDao.get(id) ?: return
        val chain = cw.chain
        if (!chain.isRunning || chain.nextAt != null) return
        Notifications.cancel(context, Notifications.chainId(id))
        val steps = cw.orderedSteps()
        val next = chain.currentStep + 1
        if (next < steps.size) {
            activateStep(chain, next, steps)
        } else {
            chainDao.updateChain(chain.copy(currentStep = -1, nextAt = null))
            Notifications.showChainFinished(context, chain)
        }
    }

    suspend fun stopChain(id: Long) {
        scheduler.cancelChain(id)
        Notifications.cancel(context, Notifications.chainId(id))
        val cw = chainDao.get(id) ?: return
        if (cw.chain.isRunning) chainDao.updateChain(cw.chain.copy(currentStep = -1, nextAt = null))
    }

    // ---------- Alarmes ----------

    suspend fun saveAlarm(alarm: AlarmEntity): Long {
        val id = if (alarm.id == 0L) alarmDao.insert(alarm) else {
            alarmDao.update(alarm)
            alarm.id
        }
        scheduleAlarm(alarm.copy(id = id))
        return id
    }

    private fun scheduleAlarm(alarm: AlarmEntity) {
        scheduler.cancelAlarm(alarm.id)
        if (alarm.enabled) {
            scheduler.scheduleAlarm(alarm.id, TimeCalc.nextAlarm(alarm.hour, alarm.minute, alarm.days))
        }
    }

    suspend fun setAlarmEnabled(id: Long, enabled: Boolean) {
        val alarm = alarmDao.get(id) ?: return
        saveAlarm(alarm.copy(enabled = enabled))
    }

    suspend fun deleteAlarm(alarm: AlarmEntity) {
        scheduler.cancelAlarm(alarm.id)
        Notifications.cancel(context, Notifications.alarmId(alarm.id))
        alarmDao.delete(alarm)
    }

    suspend fun getAlarm(id: Long): AlarmEntity? = alarmDao.get(id)

    suspend fun onAlarmFired(id: Long, snoozed: Boolean) {
        val alarm = alarmDao.get(id) ?: return
        if (!snoozed) {
            if (alarm.days == 0) {
                alarmDao.update(alarm.copy(enabled = false))
            } else {
                scheduleAlarm(alarm)
            }
        }
        Notifications.showAlarm(context, alarm)
    }

    fun dismissAlarm(id: Long) {
        Notifications.cancel(context, Notifications.alarmId(id))
    }

    fun snoozeAlarm(id: Long) {
        Notifications.cancel(context, Notifications.alarmId(id))
        scheduler.scheduleSnooze(id, now() + SNOOZE_MINUTES * 60_000L)
    }

    // ---------- Boot / atualização do app ----------

    suspend fun rescheduleAll() {
        val now = now()
        taskDao.getAll().forEach { task ->
            val due = task.dueAt
            if (!task.done && due != null && due <= now && task.repeat != Repeat.NONE) {
                saveTask(task.copy(dueAt = TimeCalc.nextOccurrence(due, task.repeat, now)))
            } else {
                scheduleTask(task)
            }
        }
        alarmDao.getAll().forEach { scheduleAlarm(it) }
        chainDao.getAll().forEach { cw ->
            val at = cw.chain.nextAt
            if (cw.chain.isRunning && at != null) {
                if (at > now) scheduler.scheduleChain(cw.chain.id, at) else onChainStepFired(cw.chain.id)
            }
        }
    }

    companion object {
        const val SNOOZE_MINUTES = 10
    }
}
