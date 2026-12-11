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
        // a ordem é calculada uma vez (fim da fila de agora) e cada livro ganha a sua: sem números repetidos
        var order = nextQueueOrder(books.books.first().filter { it.shelf == Shelf.QUEUE })
        for (b in want) {
            val mine = order++
            books.update(b.id) { cur -> if (cur.shelf != Shelf.WANT) cur else cur.copy(shelf = Shelf.QUEUE, queueOrder = mine) }
        }
        prefs.setWantMerged()
    }
}
