package com.hubwise.books.domain

/*
 * Modelo de domínio: como o app "pensa" num livro.
 * É Kotlin puro (sem Android), por isso é fácil de testar.
 * Espelha src/types/index.ts do protótipo.
 */

enum class Category(val label: String) {
    LITERATURA("Literatura"),
    FICCAO("Ficção"),
    NEGOCIOS("Negócios"),
    DESENVOLVIMENTO_PESSOAL("Desenvolvimento Pessoal"),
}

enum class BookFormat { PDF, EPUB, TXT }

enum class BookStatus {
    /** narração pronta: pode tocar */
    READY,

    /** importado, mas ainda sem narração gerada */
    NEEDS_NARRATION,
}

/** A4b: a Cadu saiu (reprovada na escuta, spike A0); a Santa é a futura voz premium. */
enum class VoiceId(val label: String) { SANTA("Santa"), FABER("Faber") }

enum class CoverMotif { ARCS, LINES, SUN, WAVES }

/** Capa ilustrativa gerada por código: uma cor (matiz 0–360) e um motivo gráfico. */
data class CoverArt(val hue: Int, val motif: CoverMotif)

/**
 * MEL-03: [part] = a parte do livro a que o capítulo pertence ("Primeira Parte"), quando o
 * sumário tem partes; [front] = começo do livro fora do sumário (capa, créditos, dedicatória).
 */
data class Chapter(val id: String, val title: String, val durationSec: Int, val part: String? = null, val front: Boolean = false) {
    /** como mostrar: número sozinho vira "Capítulo 1" (o sumário do livro diz só "1") */
    val displayTitle: String
        get() = if (title.trim().matches(Regex("\\d{1,4}"))) "Capítulo ${title.trim()}" else title

    /** com a parte, para o topo do Player: "Capítulo 1 · Primeira Parte" */
    val fullTitle: String
        get() = part?.let { "$displayTitle · ${partLabel(it)}" } ?: displayTitle
}

/** "PRIMEIRA PARTE" → "Primeira Parte" (títulos em caixa alta ficam pesados na tela) */
fun partLabel(raw: String): String =
    if (raw.any { it.isLowerCase() }) raw
    else raw.lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.titlecase() } }

/** primeiro capítulo de verdade (pula o começo do livro fora do sumário) */
fun firstMainChapter(chapters: List<Chapter>): Int = chapters.indexOfFirst { !it.front }.coerceAtLeast(0)

/** Onde o usuário parou: capítulo (a partir de 0) e segundo dentro dele. */
/** sec: segundos já ouvidos no capítulo · sentence: trecho onde a leitura parou (A4b, a partir de 0) */
data class Position(val chapterIndex: Int, val sec: Int, val sentence: Int = 0)

data class Book(
    val id: String,
    val title: String,
    val author: String,
    val category: Category,
    val format: BookFormat,
    val fileName: String,
    val fileSizeKb: Int,
    val pages: Int,
    /** instantes guardados em milissegundos desde 1970 (UTC) */
    val importedAt: Long,
    val cover: CoverArt,
    val chapters: List<Chapter>,
    val status: BookStatus,
    val voice: VoiceId,
    val speed: Float,
    val favorite: Boolean,
    val position: Position,
    val lastPlayedAt: Long?,
    val completed: Boolean,
    /** impressão digital (SHA-256) do arquivo importado; null nos livros de exemplo e do Descubra */
    val sourceHash: String? = null,
    /** MEL-01: marca manual (Quero ler / Na fila) e a posição na fila */
    val shelf: Shelf = Shelf.NONE,
    val queueOrder: Long = 0,
)

/** MEL-03: um grupo da lista de capítulos — o começo do livro, uma parte ("Primeira Parte") ou sem título */
data class ChapterGroup(val label: String?, val front: Boolean, val indices: List<Int>)

/** a lista de capítulos agrupada como no sumário: começo do livro, depois cada parte na ordem */
fun chapterGroups(chapters: List<Chapter>): List<ChapterGroup> {
    val out = ArrayList<ChapterGroup>()
    chapters.forEachIndexed { i, ch ->
        val label = if (ch.front) "Início do livro" else ch.part?.let(::partLabel)
        val last = out.lastOrNull()
        if (last != null && last.front == ch.front && last.label == label) {
            out[out.lastIndex] = last.copy(indices = last.indices + i)
        } else {
            out += ChapterGroup(label, ch.front, listOf(i))
        }
    }
    return out
}

/** quantos capítulos de verdade (sem capa, créditos e dedicatória) */
fun mainChapterCount(chapters: List<Chapter>): Int = chapters.count { !it.front }
