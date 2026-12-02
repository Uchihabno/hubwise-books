package com.hubwise.books.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/*
 * Tabelas do banco (Room). Cada classe @Entity vira uma tabela.
 * Guardamos tipos simples (texto, número); a conversão para o
 * modelo de domínio fica em Mappers.kt.
 */

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val category: String,
    val format: String,
    val fileName: String,
    val fileSizeKb: Int,
    val pages: Int,
    val importedAt: Long,
    val coverHue: Int,
    val coverMotif: String,
    val status: String,
    val voice: String,
    val speed: Float,
    val favorite: Boolean,
    val chapterIndex: Int,
    val positionSec: Int,
    val lastPlayedAt: Long?,
    val completed: Boolean,
    /** A3 (banco versão 2): impressão digital do arquivo, para reconhecer duplicatas */
    val sourceHash: String? = null,
    /** A4b (banco versão 3): trecho do capítulo onde a leitura parou */
    @ColumnInfo(defaultValue = "0") val positionSentence: Int = 0,
    /** MEL-01 (banco versão 5): Quero ler / Na fila, e a ordem na fila */
    @ColumnInfo(defaultValue = "NONE") val shelf: String = "NONE",
    @ColumnInfo(defaultValue = "0") val queueOrder: Long = 0,
)

@Entity(
    tableName = "chapters",
    foreignKeys = [
        // apagar um livro apaga os capítulos dele junto
        ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["bookId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("bookId")],
)
data class ChapterEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    /** ordem do capítulo no livro, a partir de 0 */
    val number: Int,
    val title: String,
    val durationSec: Int,
    /** MEL-03 (banco versão 6): parte do livro e começo fora do sumário */
    val part: String? = null,
    @ColumnInfo(defaultValue = "0") val front: Boolean = false,
)

/** Um livro com os seus capítulos, lido numa consulta só. */
data class BookWithChapters(
    @Embedded val book: BookEntity,
    @Relation(parentColumn = "id", entityColumn = "bookId") val chapters: List<ChapterEntity>,
)
