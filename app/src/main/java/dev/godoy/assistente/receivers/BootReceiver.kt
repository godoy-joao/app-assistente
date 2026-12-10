package dev.godoy.assistente.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.godoy.assistente.repository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** O AlarmManager esquece tudo ao reiniciar o celular; aqui reagendamos. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                context.repository.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }
}
