package com.hubwise.books.data.local

import com.hubwise.books.domain.Book
import com.hubwise.books.domain.BookFormat
import com.hubwise.books.domain.BookStatus
import com.hubwise.books.domain.Category
import com.hubwise.books.domain.Chapter
import com.hubwise.books.domain.CoverArt
import com.hubwise.books.domain.CoverMotif
import com.hubwise.books.domain.Position
import com.hubwise.books.domain.Voices
import com.hubwise.books.domain.VoiceId

/*
 * Conversão entre o banco (tipos simples) e o domínio.
 * Valores desconhecidos no banco viram um padrão seguro em vez de
 * derrubar o app — mesma ideia do validate.ts do protótipo.
 */

private inline fun <reified E : Enum<E>> enumOr(name: String, fallback: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: fallback

fun BookWithChapters.toDomain(): Book {
    val chapters = chapters.sortedBy { it.number }.map { Chapter(it.id, it.title, it.durationSec, it.part, it.front) }
    val lastIndex = (chapters.size - 1).coerceAtLeast(0)
    return Book(
        id = book.id,
        title = book.title,
        author = book.author,
        category = enumOr(book.category, Category.LITERATURA),
        format = enumOr(book.format, BookFormat.TXT),
        fileName = book.fileName,
        fileSizeKb = book.fileSizeKb,
        pages = book.pages,
        importedAt = book.importedAt,
        cover = CoverArt(book.coverHue.mod(360), enumOr(book.coverMotif, CoverMotif.ARCS)),
        chapters = chapters,
        status = enumOr(book.status, BookStatus.NEEDS_NARRATION),
        voice = Voices.usable(VoiceId.entries.firstOrNull { it.name == book.voice }),
        speed = book.speed,
        favorite = book.favorite,
        position = Position(
            chapterIndex = book.chapterIndex.coerceIn(0, lastIndex),
            sec = book.positionSec.coerceAtLeast(0),
            sentence = book.positionSentence.coerceAtLeast(0),
        ),
        lastPlayedAt = book.lastPlayedAt,
        completed = book.completed,
        sourceHash = book.sourceHash,
        shelf = enumOr(book.shelf, com.hubwise.books.domain.Shelf.NONE),
        queueOrder = book.queueOrder,
    )
}

fun Book.toEntity(): BookEntity = BookEntity(
    id = id,
    title = title,
    author = author,
    category = category.name,
    format = format.name,
    fileName = fileName,
    fileSizeKb = fileSizeKb,
    pages = pages,
    importedAt = importedAt,
    coverHue = cover.hue,
    coverMotif = cover.motif.name,
    status = status.name,
    voice = voice.name,
    speed = speed,
    favorite = favorite,
    chapterIndex = position.chapterIndex,
    positionSec = position.sec,
    positionSentence = position.sentence,
    lastPlayedAt = lastPlayedAt,
    completed = completed,
    sourceHash = sourceHash,
    shelf = shelf.name,
    queueOrder = queueOrder,
)

fun Book.chapterEntities(): List<ChapterEntity> =
    chapters.mapIndexed { i, c -> ChapterEntity(id = c.id, bookId = id, number = i, title = c.title, durationSec = c.durationSec, part = c.part, front = c.front) }
