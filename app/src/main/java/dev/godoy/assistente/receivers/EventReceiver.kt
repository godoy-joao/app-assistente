package dev.godoy.assistente.receivers

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.godoy.assistente.repository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object Actions {
    const val TASK_FIRE = "dev.godoy.assistente.TASK_FIRE"
    const val TASK_DONE = "dev.godoy.assistente.TASK_DONE"
    const val CHAIN_FIRE = "dev.godoy.assistente.CHAIN_FIRE"
    const val CHAIN_STEP_DONE = "dev.godoy.assistente.CHAIN_STEP_DONE"
    const val ALARM_FIRE = "dev.godoy.assistente.ALARM_FIRE"
    const val ALARM_SNOOZE_FIRE = "dev.godoy.assistente.ALARM_SNOOZE_FIRE"
    const val ALARM_DISMISS = "dev.godoy.assistente.ALARM_DISMISS"
    const val ALARM_SNOOZE = "dev.godoy.assistente.ALARM_SNOOZE"
}

/** Recebe os disparos do AlarmManager e os botões das notificações. */
class EventReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, -1L)
        if (id < 0) return
        val repo = context.repository
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    Actions.TASK_FIRE -> repo.onTaskReminderFired(id)
                    Actions.TASK_DONE -> repo.completeTaskFromNotification(id)
                    Actions.CHAIN_FIRE -> repo.onChainStepFired(id)
                    Actions.CHAIN_STEP_DONE -> repo.completeChainStep(id)
                    Actions.ALARM_FIRE -> repo.onAlarmFired(id, snoozed = false)
                    Actions.ALARM_SNOOZE_FIRE -> repo.onAlarmFired(id, snoozed = true)
                    Actions.ALARM_DISMISS -> repo.dismissAlarm(id)
                    Actions.ALARM_SNOOZE -> repo.snoozeAlarm(id)
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_ID = "id"

        fun pendingIntent(context: Context, action: String, id: Long): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                id.toInt(),
                Intent(context, EventReceiver::class.java).setAction(action).putExtra(EXTRA_ID, id),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
