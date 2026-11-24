package com.hubwise.books.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<BookEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<ChapterEntity>)

    /** livro e capítulos entram juntos ou nada entra */
    @Transaction
    suspend fun insertAll(books: List<BookEntity>, chapters: List<ChapterEntity>) {
        insertBooks(books)
        insertChapters(chapters)
    }
}
