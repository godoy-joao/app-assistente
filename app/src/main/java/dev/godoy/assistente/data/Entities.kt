package dev.godoy.assistente.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class Repeat { NONE, DAILY, WEEKLY }

/** Tarefa com lembrete opcional em [dueAt] (epoch millis). */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val dueAt: Long? = null,
    val repeat: Repeat = Repeat.NONE,
    val done: Boolean = false,
)

/**
 * Corrente de tarefas: uma sequência de passos. Ao concluir um passo, o próximo
 * é disparado depois da espera configurada nele.
 *
 * [currentStep] = -1 quando a corrente está parada.
 * [nextAt] != null quando o passo atual ainda está aguardando o tempo de espera;
 * null com [currentStep] >= 0 quando o passo já foi notificado e aguarda conclusão.
 */
@Entity(tableName = "chains")
data class ChainEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val currentStep: Int = -1,
    val nextAt: Long? = null,
) {
    val isRunning: Boolean get() = currentStep >= 0
}

@Entity(
    tableName = "chain_steps",
    foreignKeys = [
        ForeignKey(
            entity = ChainEntity::class,
            parentColumns = ["id"],
            childColumns = ["chainId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("chainId")],
)
data class ChainStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chainId: Long = 0,
    val position: Int = 0,
    val title: String,
    /** Minutos de espera depois do passo anterior (ou do início, no primeiro passo). */
    val delayMinutes: Int = 0,
)

data class ChainWithSteps(
    @Embedded val chain: ChainEntity,
    @Relation(parentColumn = "id", entityColumn = "chainId")
    val steps: List<ChainStepEntity>,
)

fun ChainWithSteps.orderedSteps(): List<ChainStepEntity> = steps.sortedBy { it.position }

/** Alarme. [days] é uma máscara de bits: bit 0 = segunda ... bit 6 = domingo. 0 = toca uma vez. */
@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val days: Int = 0,
    val enabled: Boolean = true,
)
