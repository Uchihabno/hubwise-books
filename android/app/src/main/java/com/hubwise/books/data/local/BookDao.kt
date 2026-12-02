package com.hubwise.books.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.hubwise.books.domain.Book
import kotlinx.coroutines.flow.Flow

/** DAO = "objeto de acesso aos dados": as consultas que o app faz no banco. */
@Dao
interface BookDao {
    /** Flow: a tela recebe a lista de novo sempre que o banco mudar. */
    @Transaction
    @Query("SELECT * FROM books ORDER BY importedAt DESC")
    fun observeAll(): Flow<List<BookWithChapters>>

    @Query("SELECT COUNT(*) FROM books")
    suspend fun count(): Int

    /*
     * ATENÇÃO: não use REPLACE para atualizar livro. No SQLite, "substituir"
     * apaga a linha antiga, e o CASCADE apagaria todos os capítulos junto.
     * Inserir livro novo: @Insert (falha se o id já existe).
     * Atualizar posição, favorito etc.: @Update / @Upsert (entram no A2/A5).
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBooks(books: List<BookEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertChapters(chapters: List<ChapterEntity>)

    @Query("SELECT EXISTS(SELECT 1 FROM books WHERE id = :id)")
    suspend fun exists(id: String): Boolean

    /** livro importado do mesmo arquivo (mesma impressão digital), se houver */
    @Query("SELECT id FROM books WHERE sourceHash = :hash LIMIT 1")
    suspend fun findBySourceHash(hash: String): String?

    @Transaction
    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getBook(id: String): BookWithChapters?

    /** Atualiza só a linha do livro (capítulos ficam intactos). */
    @Update
    suspend fun updateBook(book: BookEntity)

    /** Apaga o livro; o CASCADE apaga os capítulos junto. */
    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteBook(id: String)

    @Query("DELETE FROM chapters WHERE bookId = :bookId")
    suspend fun deleteChapters(bookId: String)

    /** MEL-03: troca os capítulos de um livro (reimportação com o sumário) e atualiza o livro, juntos */
    @Transaction
    suspend fun replaceChapters(id: String, change: (Book) -> Book): Book? {
        val current = getBook(id)?.toDomain() ?: return null
        val updated = change(current)
        deleteChapters(id)
        insertChapters(updated.chapterEntities())
        updateBook(updated.toEntity())
        return updated
    }

    /**
     * Lê o livro ATUAL do banco, aplica a mudança e grava — tudo numa transação.
     * Duas mudanças seguidas (favoritar e editar, ou o player salvando a posição
     * no A5) nunca apagam uma à outra, porque cada uma parte do que está gravado.
     * Devolve o livro como ficou (ou null se ele não existe mais).
     */
    @Transaction
    suspend fun updateWith(id: String, change: (Book) -> Book): Book? {
        val current = getBook(id)?.toDomain() ?: return null
        val updated = change(current)
        updateBook(updated.toEntity())
        return updated
    }

    /** livro e capítulos entram juntos ou nada entra */
    @Transaction
    suspend fun insertAll(books: List<BookEntity>, chapters: List<ChapterEntity>) {
        insertBooks(books)
        insertChapters(chapters)
    }
}
