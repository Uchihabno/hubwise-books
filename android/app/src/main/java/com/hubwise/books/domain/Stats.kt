package com.hubwise.books.domain

import java.time.LocalDate

/*
 * A7 · H2 — estatísticas do Perfil. Só regra (sem tela): fácil de testar.
 * Conta apenas áudio que tocou de verdade (decisão D3).
 */
data class ListeningStats(
    val todaySec: Int,
    val weekSec: Int,
    val totalSec: Int,
    /** últimos 7 dias, do mais antigo para hoje */
    val last7: List<Pair<LocalDate, Int>>,
    /** dias seguidos com pelo menos 1 minuto (hoje ainda sem ouvir não quebra a sequência) */
    val streakDays: Int,
    val booksCompleted: Int,
    val booksInProgress: Int,
    val booksTotal: Int,
)

object StatsRules {
    const val MIN_DAY_SEC = 60

    fun compute(days: Map<LocalDate, Int>, books: List<Book>, today: LocalDate): ListeningStats {
        val last7 = (6 downTo 0).map { today.minusDays(it.toLong()) }.map { it to (days[it] ?: 0) }
        var streak = 0
        var d = if ((days[today] ?: 0) >= MIN_DAY_SEC) today else today.minusDays(1)
        while ((days[d] ?: 0) >= MIN_DAY_SEC) {
            streak++
            d = d.minusDays(1)
        }
        return ListeningStats(
            todaySec = days[today] ?: 0,
            weekSec = last7.sumOf { it.second },
            totalSec = days.values.sum(),
            last7 = last7,
            streakDays = streak,
            booksCompleted = books.count { it.completed },
            booksInProgress = books.count { !it.completed && (it.position.chapterIndex > 0 || it.position.sec > 0 || it.position.sentence > 0) },
            booksTotal = books.size,
        )
    }
}
