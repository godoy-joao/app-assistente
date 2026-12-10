package dev.godoy.assistente.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ptBr: Locale = Locale.forLanguageTag("pt-BR")
private val dayFmt = DateTimeFormatter.ofPattern("EEE, dd/MM", ptBr)

fun formatTime(hour: Int, minute: Int): String = "%02d:%02d".format(hour, minute)

fun formatDateTime(millis: Long): String {
    val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val today = LocalDate.now()
    val day = when (dt.toLocalDate()) {
        today -> "Hoje"
        today.plusDays(1) -> "Amanhã"
        today.minusDays(1) -> "Ontem"
        else -> dt.format(dayFmt)
    }
    return "$day às ${formatTime(dt.hour, dt.minute)}"
}

val DAY_LETTERS = listOf("S", "T", "Q", "Q", "S", "S", "D")
private val DAY_SHORT = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")

fun formatDays(days: Int): String = when (days) {
    0 -> "Uma vez"
    0b1111111 -> "Todos os dias"
    0b0011111 -> "Dias úteis"
    0b1100000 -> "Fins de semana"
    else -> DAY_SHORT.filterIndexed { i, _ -> days and (1 shl i) != 0 }.joinToString(", ")
}
