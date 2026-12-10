package dev.godoy.assistente.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.godoy.assistente.AssistantRepository
import dev.godoy.assistente.R
import dev.godoy.assistente.data.AlarmEntity
import dev.godoy.assistente.data.ChainEntity
import dev.godoy.assistente.data.ChainStepEntity
import dev.godoy.assistente.data.TaskEntity
import dev.godoy.assistente.receivers.Actions
import dev.godoy.assistente.receivers.EventReceiver
import dev.godoy.assistente.ui.AlarmRingActivity
import dev.godoy.assistente.ui.MainActivity
import dev.godoy.assistente.ui.formatTime

object Notifications {
    private const val CH_REMINDERS = "reminders"
    private const val CH_ALARMS = "alarms"

    fun taskId(id: Long) = 100_000 + id.toInt()
    fun chainId(id: Long) = 200_000 + id.toInt()
    fun alarmId(id: Long) = 300_000 + id.toInt()

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_REMINDERS, "Tarefas e correntes", NotificationManager.IMPORTANCE_HIGH),
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_ALARMS, "Alarmes", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 800, 600, 800)
                setBypassDnd(true)
            },
        )
    }

    fun showTask(context: Context, task: TaskEntity) {
        val n = NotificationCompat.Builder(context, CH_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(task.title)
            .setContentText(task.notes.ifBlank { "Lembrete de tarefa" })
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .addAction(0, "Concluir", EventReceiver.pendingIntent(context, Actions.TASK_DONE, task.id))
            .build()
        post(context, taskId(task.id), n)
    }

    fun showChainStep(context: Context, chain: ChainEntity, index: Int, step: ChainStepEntity, total: Int) {
        val n = NotificationCompat.Builder(context, CH_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(step.title)
            .setContentText("${chain.name} · passo ${index + 1} de $total")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openApp(context))
            .setOngoing(true)
            .addAction(0, "Concluir passo", EventReceiver.pendingIntent(context, Actions.CHAIN_STEP_DONE, chain.id))
            .build()
        post(context, chainId(chain.id), n)
    }

    fun showChainFinished(context: Context, chain: ChainEntity) {
        val n = NotificationCompat.Builder(context, CH_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Corrente concluída")
            .setContentText(chain.name)
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .build()
        post(context, chainId(chain.id), n)
    }

    fun showAlarm(context: Context, alarm: AlarmEntity) {
        val ring = PendingIntent.getActivity(
            context,
            alarm.id.toInt(),
            Intent(context, AlarmRingActivity::class.java)
                .putExtra(EventReceiver.EXTRA_ID, alarm.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CH_ALARMS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(alarm.label.ifBlank { "Alarme" })
            .setContentText(formatTime(alarm.hour, alarm.minute))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(ring)
            .setFullScreenIntent(ring, true)
            .addAction(0, "Parar", EventReceiver.pendingIntent(context, Actions.ALARM_DISMISS, alarm.id))
            .addAction(
                0,
                "Soneca (${AssistantRepository.SNOOZE_MINUTES} min)",
                EventReceiver.pendingIntent(context, Actions.ALARM_SNOOZE, alarm.id),
            )
            .build()
        // Repete o som até o usuário parar ou adiar.
        n.flags = n.flags or Notification.FLAG_INSISTENT
        post(context, alarmId(alarm.id), n)
    }

    fun cancel(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    @SuppressLint("MissingPermission")
    private fun post(context: Context, id: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
