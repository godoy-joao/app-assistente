package dev.godoy.assistente.scheduling

import dev.godoy.assistente.data.Repeat
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

object TimeCalc {

    /** Próximo disparo de um alarme estritamente depois de [now]. */
    fun nextAlarm(hour: Int, minute: Int, days: Int, now: ZonedDateTime = ZonedDateTime.now()): Long {
        for (i in 0..7) {
            val candidate = now.toLocalDate().plusDays(i.toLong()).atTime(hour, minute).atZone(now.zone)
            val dayBit = 1 shl (candidate.dayOfWeek.value - 1)
            if (candidate.isAfter(now) && (days == 0 || days and dayBit != 0)) {
                return candidate.toInstant().toEpochMilli()
            }
        }
        error("Nenhum dia válido para o alarme (days=$days)")
    }

    /**
     * Avança uma tarefa recorrente pelo menos uma vez e até ficar depois de [now].
     * Usa o fuso local para respeitar horário de verão.
     */
    fun nextOccurrence(
        dueAt: Long,
        repeat: Repeat,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long {
        if (repeat == Repeat.NONE) return dueAt
        var t = Instant.ofEpochMilli(dueAt).atZone(zone)
        do {
            t = when (repeat) {
                Repeat.DAILY -> t.plusDays(1)
                Repeat.WEEKLY -> t.plusWeeks(1)
                Repeat.NONE -> t
            }
        } while (t.toInstant().toEpochMilli() <= now)
        return t.toInstant().toEpochMilli()
    }
}
