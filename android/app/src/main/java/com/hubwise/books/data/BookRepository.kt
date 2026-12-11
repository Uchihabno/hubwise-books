package com.hubwise.books.data

import com.hubwise.books.data.local.BookDao
import com.hubwise.books.data.local.chapterEntities
import com.hubwise.books.data.local.toDomain
import com.hubwise.books.data.local.toEntity
import com.hubwise.books.domain.Book
import android.database.sqlite.SQLiteConstraintException
import com.hubwise.books.importer.TextStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/*
 * Repositório: a "porta" dos ViewModels para os livros.
 * Os ViewModels não sabem que existe Room; só pedem livros aqui.
 * Assim, trocar o banco ou testar com dados falsos não mexe nas telas.
 */
class BookRepository(
    private val dao: BookDao,
    private val prefs: PrefsRepository,
    /** texto dos capítulos importados (null nos testes que não precisam) */
    private val texts: TextStore? = null,
    /**
     * livros de exemplo da primeira abertura. O app de verdade não cria nenhum (eles não têm
     * o texto da obra e mostravam progresso falso); os testes de tela continuam usando.
     */
    private val demoBooks: List<Book> = DemoBooks.all,
) {

    val books: Flow<List<Book>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    /**
     * Adiciona um livro novo (Descubra; no A3, importação).
     * Devolve false, sem erro, se já existe um livro com o mesmo id.
     */
    suspend fun add(book: Book): Boolean {
        if (dao.exists(book.id)) return false
        return try {
            dao.insertAll(listOf(book.toEntity()), book.chapterEntities())
            true
        } catch (e: SQLiteConstraintException) {
            false // dois toques quase juntos: o segundo encontra o livro já gravado
        }
    }

    /** voz e velocidade padrão para livros novos (Descubra e importação) */
    suspend fun narrationDefaults() = prefs.narrationDefaults()

    /** id do livro já importado a partir do mesmo arquivo, se houver */
    suspend fun findBySourceHash(hash: String): String? = dao.findBySourceHash(hash)

    /**
     * Muda um livro a partir do que está gravado agora (veja BookDao.updateWith).
     * Os capítulos não mudam aqui. Devolve o livro como ficou, ou null se não existe.
     */
    suspend fun update(id: String, change: (Book) -> Book): Book? = dao.updateWith(id, change)

    /** o livro como está gravado agora (null se não existe) */
    suspend fun get(id: String): Book? = dao.getBook(id)?.toDomain()

    /** MEL-03: muda o livro e também os capítulos (ex.: reimportar com o sumário do EPUB) */
    suspend fun replaceChapters(id: String, change: (Book) -> Book): Book? = dao.replaceChapters(id, change)

    /** Remove o livro; se ele estava no player, o player fica vazio. */
    suspend fun remove(bookId: String) {
        dao.deleteBook(bookId)
        texts?.delete(bookId) // o texto guardado do livro vai junto
        if (prefs.playerBookId() == bookId) prefs.setPlayerBook(null)
    }

    /**
     * Cria os livros de exemplo só na primeira abertura. A marca fica no
     * DataStore: se o usuário apagar todos os livros (A2), eles não voltam.
     */
    suspend fun seedDemoIfNeeded() {
        if (prefs.isDemoSeeded()) return
        if (dao.count() == 0 && demoBooks.isNotEmpty()) {
            val demo = demoBooks
            dao.insertAll(demo.map { it.toEntity() }, demo.flatMap { it.chapterEntities() })
        }
        prefs.setDemoSeeded()
    }
}
