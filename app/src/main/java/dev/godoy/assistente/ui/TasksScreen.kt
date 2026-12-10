package dev.godoy.assistente.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.godoy.assistente.data.Repeat
import dev.godoy.assistente.data.TaskEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(vm: AppViewModel) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<TaskEntity?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { TopAppBar(title = { Text("Tarefas") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = TaskEntity(title = "") }) {
                Icon(Icons.Filled.Add, contentDescription = "Nova tarefa")
            }
        },
    ) { p ->
        if (tasks.isEmpty()) {
            EmptyState("Nenhuma tarefa ainda.\nToque em + para criar uma.", Modifier.padding(p))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp,
                    top = p.calculateTopPadding() + 8.dp,
                    bottom = p.calculateBottomPadding() + 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(tasks, key = { it.id }) { task ->
                    TaskRow(
                        task,
                        onToggle = { vm.setTaskDone(task.id, !task.done) },
                        onClick = { editing = task },
                    )
                }
            }
        }
    }

    editing?.let { task ->
        TaskEditorDialog(
            initial = task,
            onDismiss = { editing = null },
            onSave = { vm.saveTask(it); editing = null },
            onDelete = if (task.id != 0L) ({ vm.deleteTask(task); editing = null }) else null,
        )
    }
}

@Composable
private fun TaskRow(task: TaskEntity, onToggle: () -> Unit, onClick: () -> Unit) {
    val overdue = !task.done && task.dueAt != null && task.dueAt < System.currentTimeMillis()
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(Modifier.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = task.done, onCheckedChange = { onToggle() })
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.done) TextDecoration.LineThrough else null,
                    color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                if (task.notes.isNotBlank()) {
                    Text(task.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (task.dueAt != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val color = if (overdue) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                        Icon(Icons.Filled.Schedule, null, Modifier.size(14.dp), tint = color)
                        Spacer(Modifier.width(4.dp))
                        Text(formatDateTime(task.dueAt), style = MaterialTheme.typography.labelMedium, color = color)
                        if (task.repeat != Repeat.NONE) {
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Filled.Repeat, null, Modifier.size(14.dp), tint = color)
                            Spacer(Modifier.width(2.dp))
                            Text(repeatLabel(task.repeat), style = MaterialTheme.typography.labelMedium, color = color)
                        }
                    }
                }
            }
        }
    }
}

private fun repeatLabel(r: Repeat) = when (r) {
    Repeat.NONE -> "Não repete"
    Repeat.DAILY -> "Diária"
    Repeat.WEEKLY -> "Semanal"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorDialog(
    initial: TaskEntity,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val zone = ZoneId.systemDefault()
    val initialDt = initial.dueAt?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), zone) }
    var title by remember { mutableStateOf(initial.title) }
    var notes by remember { mutableStateOf(initial.notes) }
    var date by remember { mutableStateOf(initialDt?.toLocalDate()) }
    var time by remember { mutableStateOf(initialDt?.toLocalTime()) }
    var repeat by remember { mutableStateOf(initial.repeat) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "Nova tarefa" else "Editar tarefa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Título") }, singleLine = true)
                OutlinedTextField(notes, { notes = it }, label = { Text("Notas (opcional)") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { pickDate = true },
                        label = { Text(date?.let { formatDateTime(it.atTime(0, 0).atZone(zone).toInstant().toEpochMilli()).substringBefore(" às") } ?: "Data") },
                    )
                    AssistChip(
                        onClick = { pickTime = true },
                        label = { Text(time?.let { formatTime(it.hour, it.minute) } ?: "Hora") },
                    )
                    if (date != null || time != null) {
                        TextButton(onClick = { date = null; time = null; repeat = Repeat.NONE }) { Text("Limpar") }
                    }
                }
                if (date != null || time != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Repeat.entries.forEach { r ->
                            FilterChip(selected = repeat == r, onClick = { repeat = r }, label = { Text(repeatLabel(r)) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    val dueAt = if (date == null && time == null) null else {
                        val t = time ?: LocalTime.of(9, 0)
                        var d = date ?: LocalDate.now()
                        // Só a hora informada e ela já passou hoje: assume amanhã.
                        if (date == null && d.atTime(t).isBefore(LocalDateTime.now())) d = d.plusDays(1)
                        d.atTime(t).atZone(zone).toInstant().toEpochMilli()
                    }
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            notes = notes.trim(),
                            dueAt = dueAt,
                            repeat = if (dueAt == null) Repeat.NONE else repeat,
                            // Reagendar para o futuro reabre a tarefa.
                            done = initial.done && (dueAt == null || dueAt <= System.currentTimeMillis()),
                        ),
                    )
                },
            ) { Text("Salvar") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("Excluir") }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )

    if (pickDate) {
        DatePickerModal(date ?: LocalDate.now(), onDismiss = { pickDate = false }) {
            date = it
            pickDate = false
        }
    }
    if (pickTime) {
        TimePickerDialog(time ?: LocalTime.of(9, 0), onDismiss = { pickTime = false }) {
            time = it
            pickTime = false
        }
    }
}
