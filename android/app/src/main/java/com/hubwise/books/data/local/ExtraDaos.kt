package com.hubwise.books.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** A7 · H1: uma palavra do dicionário de pronúncia (vale para todos os livros). */
@Entity(tableName = "pronunciations", indices = [Index(value = ["wordKey"], unique = true)])
data class PronunciationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** como está escrito no livro */
    val word: String,
    /** a palavra em minúsculas: não deixa repetir "Wax" e "wax" */
    val wordKey: String,
    /** como deve soar, escrito do jeito que se fala */
    val sayAs: String,
)

/** A7 · H2: segundos de áudio que tocaram de verdade em cada dia (aaaa-mm-dd, horário do celular). */
@Entity(tableName = "listening_days")
data class ListeningDayEntity(
    @PrimaryKey val day: String,
    val seconds: Int,
)

@Dao
interface PronunciationDao {
    @Query("SELECT * FROM pronunciations ORDER BY wordKey")
    fun observeAll(): Flow<List<PronunciationEntity>>

    @Query("SELECT * FROM pronunciations WHERE wordKey = :key LIMIT 1")
    suspend fun findByKey(key: String): PronunciationEntity?

    @Upsert
    suspend fun upsert(p: PronunciationEntity)

    @Query("DELETE FROM pronunciations WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ListeningDao {
    @Query("SELECT * FROM listening_days ORDER BY day")
    fun observeAll(): Flow<List<ListeningDayEntity>>

    @Query("INSERT OR IGNORE INTO listening_days(day, seconds) VALUES (:day, 0)")
    suspend fun ensureDay(day: String)

    @Query("UPDATE listening_days SET seconds = seconds + :seconds WHERE day = :day")
    suspend fun addTo(day: String, seconds: Int)
}
