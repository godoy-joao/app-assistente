package dev.godoy.assistente.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.godoy.assistente.AssistantRepository
import dev.godoy.assistente.receivers.EventReceiver
import dev.godoy.assistente.repository
import dev.godoy.assistente.ui.theme.AssistenteTheme
import java.time.LocalTime

/** Tela cheia exibida quando o alarme toca (inclusive com a tela bloqueada). */
class AlarmRingActivity : ComponentActivity() {

    private var alarmId by mutableLongStateOf(-1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        alarmId = intent.getLongExtra(EventReceiver.EXTRA_ID, -1L)

        setContent {
            AssistenteTheme {
                var label by remember { mutableStateOf("Alarme") }
                LaunchedEffect(alarmId) {
                    repository.getAlarm(alarmId)?.label?.takeIf { it.isNotBlank() }?.let { label = it }
                }
                val now = remember { LocalTime.now() }
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        Modifier.fillMaxSize().padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(formatTime(now.hour, now.minute), style = MaterialTheme.typography.displayLarge)
                        Text(label, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 8.dp))
                        Button(
                            onClick = { repository.dismissAlarm(alarmId); finish() },
                            modifier = Modifier.fillMaxWidth().padding(top = 48.dp).height(56.dp),
                        ) { Text("Parar") }
                        OutlinedButton(
                            onClick = { repository.snoozeAlarm(alarmId); finish() },
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(56.dp),
                        ) { Text("Soneca (${AssistantRepository.SNOOZE_MINUTES} min)") }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        alarmId = intent.getLongExtra(EventReceiver.EXTRA_ID, alarmId)
    }
}
