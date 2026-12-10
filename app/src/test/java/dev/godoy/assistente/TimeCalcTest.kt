package dev.godoy.assistente

import dev.godoy.assistente.data.Repeat
import dev.godoy.assistente.scheduling.TimeCalc
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TimeCalcTest {
    private val zone = ZoneId.of("America/Sao_Paulo")

    // Quarta-feira, 10/12/2025 08:00
    private val now = ZonedDateTime.of(2025, 12, 10, 8, 0, 0, 0, zone)

    private fun at(day: Int, h: Int, m: Int) =
        ZonedDateTime.of(2025, 12, day, h, m, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun alarmeUnicoMaisTardeHoje() {
        assertEquals(at(10, 9, 30), TimeCalc.nextAlarm(9, 30, 0, now))
    }

    @Test
    fun alarmeUnicoJaPassouVaiParaAmanha() {
        assertEquals(at(11, 7, 0), TimeCalc.nextAlarm(7, 0, 0, now))
    }

    @Test
    fun alarmeSoSegundaPulaParaProximaSegunda() {
        assertEquals(at(15, 7, 0), TimeCalc.nextAlarm(7, 0, 0b0000001, now))
    }

    @Test
    fun alarmeMesmoHorarioAgoraNaoDisparaDeNovo() {
        assertEquals(at(17, 8, 0), TimeCalc.nextAlarm(8, 0, 0b0000100, now))
    }

    @Test
    fun recorrenteDiariaAvancaAtePassarDeAgora() {
        val due = at(7, 9, 0)
        assertEquals(at(10, 9, 0), TimeCalc.nextOccurrence(due, Repeat.DAILY, now.toInstant().toEpochMilli(), zone))
    }

    @Test
    fun recorrenteSemanalFuturaAvancaUmaVez() {
        val due = at(12, 9, 0)
        assertEquals(at(19, 9, 0), TimeCalc.nextOccurrence(due, Repeat.WEEKLY, now.toInstant().toEpochMilli(), zone))
    }
}
