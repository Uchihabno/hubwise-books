package com.hubwise.books.domain

import com.hubwise.books.data.DemoBooks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** MEL-01 — status de leitura e a fila. */
class ReadingStatusTest {
    private val base = DemoBooks.all.first { it.id == "memorias-postumas" } // não iniciado
    private fun book(id: String, shelf: Shelf = Shelf.NONE, order: Long = 0, imported: Long = 0) =
        base.copy(id = id, shelf = shelf, queueOrder = order, importedAt = imported, status = BookStatus.READY)

    @Test fun status_automaticos_vencem_a_marca() {
        assertEquals(ReadingStatus.NONE, book("a").readingStatus)
        // MEL-05: "Quero ler" saiu; o que sobrou marcado assim conta como fila
        assertEquals(ReadingStatus.QUEUED, book("a", Shelf.WANT).readingStatus)
        assertEquals(ReadingStatus.QUEUED, book("a", Shelf.QUEUE).readingStatus)
        // só abrir no Player (lastPlayedAt) não é começar
        assertEquals(ReadingStatus.QUEUED, book("a", Shelf.QUEUE).copy(lastPlayedAt = 5).readingStatus)
        // a voz tocou (STARTED) ou já há tempo ouvido: Lendo
        assertEquals(ReadingStatus.READING, book("a", Shelf.STARTED).readingStatus)
        assertEquals(ReadingStatus.READING, book("a", Shelf.QUEUE).copy(position = Position(1, 10)).readingStatus)
        // Lido só ao terminar tudo
        assertEquals(ReadingStatus.READ, book("a", Shelf.STARTED).copy(completed = true).readingStatus)
        // Recomeçar: volta a ficar sem marca até tocar de novo
        assertEquals(ReadingStatus.NONE, book("a", Shelf.STARTED).copy(position = Position(1, 10)).restarted().readingStatus)
    }

    @Test fun fila_em_ordem_e_proximo() {
        val books = listOf(book("c", Shelf.QUEUE, 3), book("a", Shelf.QUEUE, 1), book("w"), book("b", Shelf.QUEUE, 2))
        assertEquals(listOf("a", "b", "c"), queueOf(books).map { it.id })
        assertEquals(2, queuePosition(books, "b"))
        assertNull(queuePosition(books, "w"))
        assertEquals("a", nextInQueue(books)?.id)
        assertEquals(4L, nextQueueOrder(books))
        // o próximo precisa ter texto para a voz ler
        val noText = books.map { if (it.id == "a") it.copy(status = BookStatus.NEEDS_NARRATION) else it }
        assertEquals("b", nextInQueue(noText)?.id)
    }

    @Test fun subir_e_descer_na_fila() {
        val books = listOf(book("a", Shelf.QUEUE, 1), book("b", Shelf.QUEUE, 2), book("c", Shelf.QUEUE, 3))
        val up = moveInQueue(books, "c", -1).associate { it.id to it.queueOrder }
        assertEquals(mapOf("b" to 3L, "c" to 2L), up)
        assertTrue(moveInQueue(books, "a", -1).isEmpty()) // já é o primeiro
        assertTrue(moveInQueue(books, "c", +1).isEmpty()) // já é o último
        // ordens repetidas (dados antigos) são renumeradas
        val dup = listOf(book("a", Shelf.QUEUE, 1, imported = 1), book("b", Shelf.QUEUE, 1, imported = 2))
        val fixed = moveInQueue(dup, "b", -1).associate { it.id to it.queueOrder }
        assertEquals(mapOf("a" to 2L), fixed) // "b" já ficou com 1
    }
}
