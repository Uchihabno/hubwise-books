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

enum class VoiceId(val label: String) { SANTA("Santa"), FABER("Faber"), CADU("Cadu") }

enum class CoverMotif { ARCS, LINES, SUN, WAVES }

/** Capa ilustrativa gerada por código: uma cor (matiz 0–360) e um motivo gráfico. */
data class CoverArt(val hue: Int, val motif: CoverMotif)

data class Chapter(val id: String, val title: String, val durationSec: Int)

/** Onde o usuário parou: capítulo (a partir de 0) e segundo dentro dele. */
data class Position(val chapterIndex: Int, val sec: Int)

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
)
