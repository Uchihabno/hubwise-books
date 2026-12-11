package com.hubwise.books.domain

/*
 * MEL-01 · Status de leitura.
 * Lendo e Lido são automáticos (vêm do progresso); Quero ler e Na fila são
 * marcas do usuário (a "prateleira") e valem só enquanto o livro não começou.
 * Cada livro fica em um status só.
 */

/**
 * Marca guardada no livro: lista de desejos (sem ordem), fila (em ordem), ou
 * STARTED, que a voz grava quando o livro toca de verdade (não basta abrir no Player).
 */
enum class Shelf { NONE, WANT, QUEUE, STARTED }

enum class ReadingStatus(val label: String) {
    NONE("Sem marca"),
    WANT("Quero ler"),
    QUEUED("Na fila"),
    READING("Lendo"),
    READ("Lido"),
}

val Book.readingStatus: ReadingStatus
    get() = when {
        completed -> ReadingStatus.READ // só quando terminou o livro todo
        // tocou de verdade (a voz gravou a posição); abrir no Player sem dar play não conta
        listenedSec > 0 || shelf == Shelf.STARTED -> ReadingStatus.READING
        // MEL-05: "Quero ler" saiu; o que estava lá conta como "Na fila" (a migração já move de vez)
        shelf == Shelf.QUEUE || shelf == Shelf.WANT -> ReadingStatus.QUEUED
        else -> ReadingStatus.NONE
    }

/** a fila, na ordem em que vai ser ouvida */
fun queueOf(books: List<Book>): List<Book> =
    books.filter { it.readingStatus == ReadingStatus.QUEUED }
        // MEL-05: antigos "Quero ler" ainda não migrados ficam no fim, na ordem de importação
        .sortedWith(compareBy<Book> { if (it.shelf == Shelf.WANT) 1 else 0 }.thenBy { if (it.shelf == Shelf.WANT) 0L else it.queueOrder }.thenBy { it.importedAt })

/** posição na fila (1, 2, 3…) ou null */
fun queuePosition(books: List<Book>, bookId: String): Int? =
    queueOf(books).indexOfFirst { it.id == bookId }.takeIf { it >= 0 }?.plus(1)

/** o próximo a ouvir: o primeiro da fila que tem texto para a voz ler */
fun nextInQueue(books: List<Book>): Book? = queueOf(books).firstOrNull { it.status == BookStatus.READY }

/** número para entrar no fim da fila */
fun nextQueueOrder(books: List<Book>): Long = (queueOf(books).maxOfOrNull { it.queueOrder } ?: 0L) + 1

/**
 * Subir (-1) ou descer (+1) na fila: troca de lugar com o vizinho.
 * Devolve os livros que mudaram (com a ordem nova), ou vazio se já está na ponta.
 */
fun moveInQueue(books: List<Book>, bookId: String, delta: Int): List<Book> {
    val q = queueOf(books)
    val i = q.indexOfFirst { it.id == bookId }
    val j = i + delta
    if (i < 0 || j !in q.indices) return emptyList()
    // renumera a fila inteira (1, 2, 3…) já com a troca: ordens repetidas antigas não atrapalham
    val reordered = q.toMutableList().apply { add(j, removeAt(i)) }
    return reordered.mapIndexedNotNull { k, b -> if (b.queueOrder != k + 1L) b.copy(queueOrder = k + 1L) else null }
}
