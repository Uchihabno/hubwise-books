package com.hubwise.books.importer

import com.hubwise.books.domain.Chapter
import com.hubwise.books.domain.Position
import com.hubwise.books.domain.firstMainChapter
import com.hubwise.books.narration.Sentences
import kotlin.math.roundToInt

/**
 * MEL-03: reimportar um livro que já está na biblioteca organiza os capítulos como no
 * sumário. O progresso não pode se perder: a posição antiga (capítulo + trecho) é
 * levada para o mesmo ponto do texto na divisão nova.
 */
object Restructure {
    private const val PROBE = 160

    /** a estrutura mudou? (títulos, partes ou começo do livro diferentes) */
    fun changed(old: List<Chapter>, new: List<RawChapter>): Boolean =
        old.size != new.size || old.zip(new).any { (o, n) -> o.title != n.title || o.part != n.part || o.front != n.front }

    private fun norm(s: String): String = buildString { s.forEach { if (it.isLetterOrDigit()) append(it.lowercaseChar()) } }

    /**
     * [oldText] = texto do capítulo onde o usuário parou (null quando o livro veio do backup sem texto).
     * Procura o começo desse capítulo no texto novo e conta as letras até o trecho onde parou.
     */
    fun position(old: Position, oldChapters: List<Chapter>, oldText: String?, newRaw: List<RawChapter>, newChapters: List<Chapter>): Position {
        if (newChapters.isEmpty()) return Position(0, 0)
        if (old.chapterIndex == 0 && old.sentence == 0 && old.sec == 0) return Position(0, 0)
        if (oldText != null) {
            val oldNorm = norm(oldText)
            val probe = oldNorm.take(PROBE)
            if (probe.length >= 20) {
                val newNorms = newRaw.map { norm(it.text) }
                // começa procurando pelo mesmo índice e vizinhos (mais provável), depois em todos
                val order = newNorms.indices.sortedBy { kotlin.math.abs(it - old.chapterIndex) }
                for (i in order) {
                    val at = newNorms[i].indexOf(probe)
                    if (at < 0) continue
                    val target = at + Sentences.lettersBefore(Sentences.split(oldText), old.sentence)
                    return at(i, target, newRaw[i].text, newChapters[i])
                }
            }
        }
        // sem o texto antigo: mesmo título, mesmo trecho
        val title = oldChapters.getOrNull(old.chapterIndex)?.title
        val same = newChapters.indexOfFirst { it.title == title }
        if (same >= 0) {
            val parts = Sentences.split(newRaw[same].text)
            val s = old.sentence.coerceIn(0, (parts.size - 1).coerceAtLeast(0))
            return Position(same, secOf(parts, s, newChapters[same]), s)
        }
        return Position(firstMainChapter(newChapters), 0, 0)
    }

    private fun at(chapter: Int, target: Int, text: String, ch: Chapter): Position {
        val parts = Sentences.split(text)
        var acc = 0
        var j = 0
        while (j < parts.size) {
            val n = parts[j].count(Char::isLetterOrDigit)
            if (acc + n > target) break
            acc += n
            j++
        }
        val s = j.coerceIn(0, (parts.size - 1).coerceAtLeast(0))
        return Position(chapter, secOf(parts, s, ch), s)
    }

    /** segundos estimados até o trecho (o Player usa para a barra de progresso); trecho 0 = começo */
    private fun secOf(parts: List<String>, s: Int, ch: Chapter): Int {
        if (s == 0 || parts.isEmpty()) return 0
        val total = parts.sumOf { it.count(Char::isLetterOrDigit) }.coerceAtLeast(1)
        return (Sentences.lettersBefore(parts, s).toDouble() / total * ch.durationSec).roundToInt()
    }
}
