package com.hubwise.books.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * Regras sobre livros, portadas de src/state/selectors.ts e
 * src/services/format.ts do protótipo. As telas não fazem contas:
 * perguntam aqui. Cada regra tem teste em BookRulesTest.
 */

val Book.totalSec: Int get() = chapters.sumOf { it.durationSec }

/** segundos já ouvidos (livro concluído = tudo) */
val Book.listenedSec: Int
    get() {
        if (completed) return totalSec
        val before = chapters.take(position.chapterIndex).sumOf { it.durationSec }
        return before + position.sec
    }

/** progresso de 0 a 1 (conta em Double, como o protótipo, para arredondar igual) */
val Book.progressExact: Double
    get() {
        val total = totalSec
        return if (total > 0) min(1.0, listenedSec.toDouble() / total) else 0.0
    }

/** progresso de 0 a 1 para desenhar barras */
val Book.progress: Float get() = progressExact.toFloat()

val Book.remainingSec: Int get() = max(0, totalSec - listenedSec)

val Book.isStarted: Boolean get() = completed || listenedSec > 0

/** Rótulo curto de situação, usado em cards e listas */
val Book.statusLabel: String
    get() = when {
        status == BookStatus.NEEDS_NARRATION -> "Aguardando narração"
        completed -> "Concluído"
        !isStarted -> "Não iniciado"
        else -> "${(progressExact * 100).roundToInt()}% ouvido"
    }

/** Continue ouvindo: começados, não concluídos, com narração — o mais recente primeiro */
fun continueListening(books: List<Book>): List<Book> =
    books
        .filter { it.status == BookStatus.READY && !it.completed && it.isStarted && it.lastPlayedAt != null }
        .sortedByDescending { it.lastPlayedAt }

/** 5400 → "1h 30min" · 600 → "10min" · 30 → "menos de 1 min" */
fun formatDuration(totalSec: Int): String {
    if (totalSec in 1..59) return "menos de 1 min"
    val totalMin = max(0, (totalSec / 60.0).roundToInt())
    val h = totalMin / 60
    val m = totalMin % 60
    return when {
        h == 0 -> "${m}min"
        m == 0 -> "${h}h"
        else -> "${h}h ${m}min"
    }
}
