package com.hubwise.books.domain

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

/*
 * Regras da Biblioteca e das ações de livro, portadas de
 * src/state/selectors.ts e src/state/reducer.ts do protótipo.
 * Kotlin puro: testadas em LibraryRulesTest.
 */

/** Filtro da Biblioteca: todos, favoritos ou uma categoria. */
sealed interface LibraryFilter {
    data object All : LibraryFilter
    data object Favorites : LibraryFilter
    data class Of(val category: Category) : LibraryFilter

    /** texto guardado nas preferências */
    val key: String
        get() = when (this) {
            All -> "all"
            Favorites -> "favorites"
            is Of -> category.name
        }

    companion object {
        fun fromKey(key: String?): LibraryFilter = when (key) {
            null, "all" -> All
            "favorites" -> Favorites
            else -> Category.entries.firstOrNull { it.name == key }?.let { Of(it) } ?: All
        }
    }
}

enum class LibrarySort(val label: String) { RECENT("Mais recentes"), PROGRESS("Progresso"), TITLE("Título (A–Z)") }

enum class LibraryView { GRID, LIST }

private val ptBr = Locale.forLanguageTag("pt-BR")
private val collator: Collator = Collator.getInstance(ptBr).apply { strength = Collator.PRIMARY }

/** "Memórias" → "memorias": busca sem acento e sem maiúsculas */
fun normalize(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(ptBr)
        .trim()

/** Chips que aparecem: Todos, Favoritos e só as categorias presentes na biblioteca */
fun filterChips(books: List<Book>): List<LibraryFilter> =
    listOf(LibraryFilter.All, LibraryFilter.Favorites) +
        Category.entries.filter { c -> books.any { it.category == c } }.map { LibraryFilter.Of(it) }

/** Filtro salvo que não tem mais chip (categoria esvaziou) vale como "Todos" */
fun activeFilter(saved: LibraryFilter, books: List<Book>): LibraryFilter =
    if (saved in filterChips(books)) saved else LibraryFilter.All

fun filterBooks(books: List<Book>, query: String, filter: LibraryFilter): List<Book> {
    val q = normalize(query)
    return books.filter { b ->
        val passFilter = when (filter) {
            LibraryFilter.All -> true
            LibraryFilter.Favorites -> b.favorite
            is LibraryFilter.Of -> b.category == filter.category
        }
        passFilter && (q.isEmpty() || normalize(b.title).contains(q) || normalize(b.author).contains(q))
    }
}

fun sortBooks(books: List<Book>, sort: LibrarySort): List<Book> = when (sort) {
    LibrarySort.TITLE -> books.sortedWith { a, b -> collator.compare(a.title, b.title) }
    // em andamento (mais avançado primeiro) → não iniciados → concluídos
    LibrarySort.PROGRESS -> books.sortedWith(
        compareBy<Book> { if (it.completed) 2 else if (it.isStarted) 0 else 1 }
            .thenByDescending { it.progressExact }
            .thenComparator { a, b -> collator.compare(a.title, b.title) },
    )
    // mais recente entre "ouvido" e "importado"
    LibrarySort.RECENT -> books.sortedByDescending { it.lastPlayedAt ?: it.importedAt }
}

enum class ChapterState { DONE, CURRENT, TODO }

fun Book.chapterState(index: Int): ChapterState = when {
    completed || index < position.chapterIndex -> ChapterState.DONE
    index == position.chapterIndex && isStarted -> ChapterState.CURRENT
    else -> ChapterState.TODO
}

/** Rótulo da ação principal nos Detalhes */
val Book.mainActionLabel: String
    get() = when {
        status != BookStatus.READY -> "Configurar narração"
        completed -> "Ouvir de novo"
        isStarted -> "Continuar"
        else -> "Ouvir"
    }

/** "1.25x" */
fun formatSpeed(speed: Float): String {
    val s = if (speed == speed.toInt().toFloat()) "${speed.toInt()}" else speed.toString().trimEnd('0')
    return "${s}x"
}

/** Tempo que falta ouvindo na velocidade do livro */
val Book.remainingAtSpeedSec: Int get() = (remainingSec / speed.coerceAtLeast(0.1f)).toInt()

/** O que significa tocar num capítulo da lista */
enum class ChapterTap { RESUME, START_HERE, ASK_CONFIRM }

/**
 * Regra T40 do protótipo: tocar no capítulo atual retoma de onde parou;
 * num livro nunca começado, começa dali; num livro já começado, pede
 * confirmação (o ponto salvo será substituído).
 */
fun Book.chapterTap(index: Int): ChapterTap = when {
    !completed && index == position.chapterIndex -> ChapterTap.RESUME
    !(completed || position.chapterIndex > 0 || position.sec > 0) -> ChapterTap.START_HERE
    else -> ChapterTap.ASK_CONFIRM
}

/**
 * Carrega para ouvir (player/load do protótipo): livro concluído recomeça;
 * capítulo escolhido começa do início dele; marca o "ouvido por último".
 */
fun Book.loadedForListening(now: Long, chapterIndex: Int? = null): Book {
    val base = if (completed) copy(completed = false, position = Position(0, 0)) else this
    val pos = if (chapterIndex != null && chapterIndex in chapters.indices) Position(chapterIndex, 0) else base.position
    return base.copy(position = pos, lastPlayedAt = now)
}

/** Recomeçar: volta ao início do capítulo 1 */
fun Book.restarted(): Book = copy(position = Position(0, 0), completed = false)
