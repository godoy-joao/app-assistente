package dev.godoy.assistente.scheduling

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dev.godoy.assistente.receivers.Actions
import dev.godoy.assistente.receivers.EventReceiver
import dev.godoy.assistente.ui.MainActivity

/** Fino invólucro sobre o AlarmManager. Cada tipo de evento usa uma action própria. */
class Scheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun scheduleTask(id: Long, at: Long) = exact(at, broadcast(Actions.TASK_FIRE, id))
    fun cancelTask(id: Long) = alarmManager.cancel(broadcast(Actions.TASK_FIRE, id))

    fun scheduleChain(id: Long, at: Long) = exact(at, broadcast(Actions.CHAIN_FIRE, id))
    fun cancelChain(id: Long) = alarmManager.cancel(broadcast(Actions.CHAIN_FIRE, id))

    fun scheduleAlarm(id: Long, at: Long) = alarmClock(at, broadcast(Actions.ALARM_FIRE, id), id)
    fun scheduleSnooze(id: Long, at: Long) = alarmClock(at, broadcast(Actions.ALARM_SNOOZE_FIRE, id), id)

    fun cancelAlarm(id: Long) {
        alarmManager.cancel(broadcast(Actions.ALARM_FIRE, id))
        alarmManager.cancel(broadcast(Actions.ALARM_SNOOZE_FIRE, id))
    }

    private fun canExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    private fun exact(at: Long, pi: PendingIntent) {
        if (canExact()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    /** setAlarmClock: aparece no ícone de alarme da barra de status e ignora economia de bateria. */
    private fun alarmClock(at: Long, pi: PendingIntent, id: Long) {
        if (!canExact()) {
            exact(at, pi)
            return
        }
        val show = PendingIntent.getActivity(
            context,
            id.toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi)
    }

    private fun broadcast(action: String, id: Long): PendingIntent =
        EventReceiver.pendingIntent(context, action, id)
}
