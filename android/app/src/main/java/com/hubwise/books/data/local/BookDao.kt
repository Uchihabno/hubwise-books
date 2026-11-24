package com.hubwise.books.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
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

    /** Atualiza só a linha do livro (capítulos ficam intactos). */
    @Update
    suspend fun updateBook(book: BookEntity)

    /** Apaga o livro; o CASCADE apaga os capítulos junto. */
    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteBook(id: String)

    /** livro e capítulos entram juntos ou nada entra */
    @Transaction
    suspend fun insertAll(books: List<BookEntity>, chapters: List<ChapterEntity>) {
        insertBooks(books)
        insertChapters(chapters)
    }
}
