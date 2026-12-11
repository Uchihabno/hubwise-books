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
        if (old.chapterIndex == 0 && old.sec == 0 && old.sentence == 0) return Position(0, 0)
        if (oldText != null) {
            val oldParts = Sentences.split(oldText)
            // posição antiga só em segundos (antes do A4b): o trecho é estimado como o narrador faz
            val oldSentence = if (old.sentence == 0 && old.sec > 0) {
                val chSec = oldChapters.getOrNull(old.chapterIndex)?.durationSec ?: 0
                if (chSec > 0) (old.sec.toLong() * oldParts.size / chSec).toInt().coerceIn(0, (oldParts.size - 1).coerceAtLeast(0)) else 0
            } else {
                old.sentence
            }
            val probe = norm(oldText).take(PROBE)
            if (probe.length >= 20) {
                val newNorms = newRaw.map { norm(it.text) }
                // começa procurando pelo mesmo índice e vizinhos (mais provável), depois em todos
                val order = newNorms.indices.sortedBy { kotlin.math.abs(it - old.chapterIndex) }
                for (i in order) {
                    val at = newNorms[i].indexOf(probe)
                    if (at < 0) continue
                    val target = at + Sentences.lettersBefore(oldParts, oldSentence)
                    return at(i, target, newRaw[i].text, newChapters[i])
                }
            }
        }
        return proportional(old, oldChapters, newRaw, newChapters)
    }

    /**
     * Sem o texto antigo (livro que veio do backup): o mesmo ponto do livro em proporção —
     * a fração já ouvida na divisão antiga vira o capítulo e o trecho da divisão nova.
     */
    private fun proportional(old: Position, oldChapters: List<Chapter>, newRaw: List<RawChapter>, newChapters: List<Chapter>): Position {
        val oldTotal = oldChapters.sumOf { it.durationSec }
        val newTotal = newChapters.sumOf { it.durationSec }
        if (oldTotal <= 0 || newTotal <= 0) return Position(firstMainChapter(newChapters), 0, 0)
        val ch = old.chapterIndex.coerceIn(0, (oldChapters.size - 1).coerceAtLeast(0))
        val within = old.sec.coerceIn(0, oldChapters.getOrNull(ch)?.durationSec ?: 0)
        val heard = oldChapters.take(ch).sumOf { it.durationSec } + within
        var target = heard.toDouble() / oldTotal * newTotal
        for (i in newChapters.indices) {
            val d = newChapters[i].durationSec
            if (target < d || i == newChapters.lastIndex) {
                val parts = Sentences.split(newRaw[i].text)
                val frac = if (d > 0) (target / d).coerceIn(0.0, 1.0) else 0.0
                val letters = (parts.sumOf { it.count(Char::isLetterOrDigit) } * frac).toInt()
                return at(i, letters, newRaw[i].text, newChapters[i])
            }
            target -= d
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
