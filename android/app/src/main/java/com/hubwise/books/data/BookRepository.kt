package com.hubwise.books.data

import com.hubwise.books.data.local.BookDao
import com.hubwise.books.data.local.chapterEntities
import com.hubwise.books.data.local.toDomain
import com.hubwise.books.data.local.toEntity
import com.hubwise.books.domain.Book
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/*
 * Repositório: a "porta" dos ViewModels para os livros.
 * Os ViewModels não sabem que existe Room; só pedem livros aqui.
 * Assim, trocar o banco ou testar com dados falsos não mexe nas telas.
 */
class BookRepository(private val dao: BookDao, private val prefs: PrefsRepository) {

    val books: Flow<List<Book>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    /** Adiciona um livro novo (Descubra; no A3, importação). */
    suspend fun add(book: Book) {
        dao.insertAll(listOf(book.toEntity()), book.chapterEntities())
    }

    /**
     * Salva mudanças do livro (título, favorito, posição...).
     * Os capítulos não mudam aqui, por isso só a linha do livro é atualizada.
     */
    suspend fun update(book: Book) {
        dao.updateBook(book.toEntity())
    }

    /** Remove o livro; se ele estava no player, o player fica vazio. */
    suspend fun remove(bookId: String) {
        dao.deleteBook(bookId)
        if (prefs.playerBookId() == bookId) prefs.setPlayerBook(null)
    }

    /**
     * Cria os livros de exemplo só na primeira abertura. A marca fica no
     * DataStore: se o usuário apagar todos os livros (A2), eles não voltam.
     */
    suspend fun seedDemoIfNeeded() {
        if (prefs.isDemoSeeded()) return
        if (dao.count() == 0) {
            val demo = DemoBooks.all
            dao.insertAll(demo.map { it.toEntity() }, demo.flatMap { it.chapterEntities() })
        }
        prefs.setDemoSeeded()
    }
}
