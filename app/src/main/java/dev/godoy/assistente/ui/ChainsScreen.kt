package dev.godoy.assistente.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.godoy.assistente.data.ChainEntity
import dev.godoy.assistente.data.ChainStepEntity
import dev.godoy.assistente.data.ChainWithSteps
import dev.godoy.assistente.data.orderedSteps

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChainsScreen(vm: AppViewModel) {
    val chains by vm.chains.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<ChainWithSteps?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { TopAppBar(title = { Text("Correntes de tarefas") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = ChainWithSteps(ChainEntity(name = ""), emptyList()) }) {
                Icon(Icons.Filled.Add, contentDescription = "Nova corrente")
            }
        },
    ) { p ->
        if (chains.isEmpty()) {
            EmptyState(
                "Nenhuma corrente ainda.\n\nUma corrente é uma sequência de passos: " +
                    "ao concluir um passo, o próximo é lembrado depois do tempo de espera que você definir.",
                Modifier.padding(p),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp,
                    top = p.calculateTopPadding() + 8.dp,
                    bottom = p.calculateBottomPadding() + 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(chains, key = { it.chain.id }) { cw ->
                    ChainCard(
                        cw,
                        onClick = { editing = cw },
                        onStart = { vm.startChain(cw.chain.id) },
                        onCompleteStep = { vm.completeChainStep(cw.chain.id) },
                        onStop = { vm.stopChain(cw.chain.id) },
                    )
                }
            }
        }
    }

    editing?.let { cw ->
        ChainEditor(
            initial = cw,
            onDismiss = { editing = null },
            onSave = { chain, steps -> vm.saveChain(chain, steps); editing = null },
            onDelete = if (cw.chain.id != 0L) ({ vm.deleteChain(cw.chain); editing = null }) else null,
        )
    }
}

@Composable
private fun ChainCard(
    cw: ChainWithSteps,
    onClick: () -> Unit,
    onStart: () -> Unit,
    onCompleteStep: () -> Unit,
    onStop: () -> Unit,
) {
    val chain = cw.chain
    val steps = cw.orderedSteps()
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (chain.isRunning) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(chain.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${steps.size} passo(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (chain.isRunning && chain.currentStep < steps.size) {
                val step = steps[chain.currentStep]
                val pos = "Passo ${chain.currentStep + 1}/${steps.size}: ${step.title}"
                Text(pos, style = MaterialTheme.typography.bodyLarge)
                val next = chain.nextAt
                Text(
                    if (next != null) "Será lembrado ${formatDateTime(next).replaceFirstChar { it.lowercase() }}"
                    else "Aguardando você concluir",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!chain.isRunning) {
                    Button(onClick = onStart, enabled = steps.isNotEmpty()) { Text("Iniciar") }
                } else {
                    if (chain.nextAt == null) Button(onClick = onCompleteStep) { Text("Concluir passo") }
                    OutlinedButton(onClick = onStop) { Text("Parar") }
                }
            }
        }
    }
}

private class StepDraft(title: String, delay: String) {
    var title by mutableStateOf(title)
    var delay by mutableStateOf(delay)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChainEditor(
    initial: ChainWithSteps,
    onDismiss: () -> Unit,
    onSave: (ChainEntity, List<ChainStepEntity>) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember { mutableStateOf(initial.chain.name) }
    val drafts = remember {
        mutableStateListOf<StepDraft>().apply {
            initial.orderedSteps().forEach { add(StepDraft(it.title, it.delayMinutes.toString())) }
            if (isEmpty()) add(StepDraft("", "0"))
        }
    }
    val valid = name.isNotBlank() && drafts.any { it.title.isNotBlank() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(if (initial.chain.id == 0L) "Nova corrente" else "Editar corrente") },
                        navigationIcon = {
                            IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Fechar") }
                        },
                        actions = {
                            if (onDelete != null) {
                                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Excluir") }
                            }
                            TextButton(enabled = valid, onClick = {
                                val steps = drafts.filter { it.title.isNotBlank() }.map {
                                    ChainStepEntity(title = it.title.trim(), delayMinutes = it.delay.toIntOrNull()?.coerceAtLeast(0) ?: 0)
                                }
                                onSave(initial.chain.copy(name = name.trim()), steps)
                            }) { Text("Salvar") }
                        },
                    )
                },
            ) { p ->
                LazyColumn(
                    modifier = Modifier.imePadding(),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp,
                        top = p.calculateTopPadding() + 8.dp,
                        bottom = p.calculateBottomPadding() + 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        OutlinedTextField(
                            name, { name = it },
                            label = { Text("Nome da corrente") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item {
                        Text(
                            "Espera = minutos depois de concluir o passo anterior " +
                                "(no primeiro passo, depois de iniciar). Use 0 para lembrar na hora.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    itemsIndexed(drafts) { i, d ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${i + 1}.", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                d.title, { d.title = it },
                                label = { Text("Passo") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                d.delay, { v -> d.delay = v.filter { it.isDigit() }.take(4) },
                                label = { Text("Espera") },
                                suffix = { Text("min") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(110.dp),
                            )
                            IconButton(onClick = { drafts.removeAt(i) }, enabled = drafts.size > 1) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remover passo")
                            }
                        }
                    }
                    item {
                        FilledTonalButton(onClick = { drafts.add(StepDraft("", "0")) }) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Text("Adicionar passo", Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }
    }
}
