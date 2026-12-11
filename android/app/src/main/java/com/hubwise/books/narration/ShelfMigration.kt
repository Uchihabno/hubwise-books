package com.hubwise.books.narration

import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.domain.Shelf
import com.hubwise.books.domain.nextQueueOrder
import kotlinx.coroutines.flow.first

/**
 * MEL-05: a aba "Quero ler" saiu. Uma vez só, os livros que estavam nela entram
 * no fim da fila ("Na fila"), na ordem em que foram importados.
 */
object ShelfMigration {
    suspend fun run(prefs: PrefsRepository, books: BookRepository) {
        if (prefs.wantMerged()) return
        val want = books.books.first().filter { it.shelf == Shelf.WANT }.sortedBy { it.importedAt }
        for (b in want) {
            val order = nextQueueOrder(books.books.first().filter { it.shelf == Shelf.QUEUE })
            books.update(b.id) { cur -> if (cur.shelf != Shelf.WANT) cur else cur.copy(shelf = Shelf.QUEUE, queueOrder = order) }
        }
        prefs.setWantMerged()
    }
}
