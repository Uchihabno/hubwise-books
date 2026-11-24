package com.hubwise.books.importer

import com.hubwise.books.domain.Book
import com.hubwise.books.domain.BookFormat
import com.hubwise.books.domain.BookStatus
import com.hubwise.books.domain.Category
import com.hubwise.books.domain.Chapter
import com.hubwise.books.domain.CoverArt
import com.hubwise.books.domain.CoverMotif
import com.hubwise.books.domain.Position
import com.hubwise.books.domain.VoiceId
import com.hubwise.books.domain.normalize
import java.security.MessageDigest
import kotlin.math.roundToInt

/*
 * Funções puras da importação: descobrir o formato, ler, e montar o
 * Book que vai para a biblioteca. Sem Android: testado em ImporterTest.
 */
object Importer {

    /** Formato pela extensão; se não houver, pelos primeiros bytes. null = não suportado. */
    fun detectFormat(fileName: String, bytes: ByteArray): BookFileFormat? {
        when (fileName.substringAfterLast('.', "").lowercase()) {
            "pdf" -> return BookFileFormat.PDF
            "epub" -> return BookFileFormat.EPUB
            "txt", "text" -> return BookFileFormat.TXT
            "" -> {}
            else -> return null // .docx, .mobi, .jpg...
        }
        return when {
            bytes.startsWith("%PDF") -> BookFileFormat.PDF
            bytes.startsWith("PK") && String(bytes, 0, minOf(bytes.size, 200), Charsets.ISO_8859_1).contains("application/epub+zip") -> BookFileFormat.EPUB
            else -> null
        }
    }

    private fun ByteArray.startsWith(prefix: String) =
        size >= prefix.length && prefix.indices.all { this[it] == prefix[it].code.toByte() }

    /** Lê o arquivo no formato detectado (lança ImportException). */
    fun read(fileName: String, bytes: ByteArray): Pair<BookFileFormat, ExtractedBook> {
        if (bytes.isEmpty()) throw ImportException(ImportErrorKind.EMPTY)
        val format = detectFormat(fileName, bytes) ?: throw ImportException(ImportErrorKind.UNSUPPORTED)
        val book = when (format) {
            BookFileFormat.TXT -> TxtReader.read(bytes)
            BookFileFormat.EPUB -> EpubReader.read(bytes)
            BookFileFormat.PDF -> PdfReader.read(bytes)
        }
        if (book.chapters.isEmpty()) throw ImportException(ImportErrorKind.EMPTY)
        return format to book
    }

    /** Impressão digital do arquivo: o mesmo arquivo importado de novo é reconhecido. */
    fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    /** "Dom Casmurro (1899).pdf" → "Dom Casmurro (1899)"; "o_alienista-v2" → "o alienista v2" */
    fun titleFromFileName(fileName: String): String =
        fileName.substringBeforeLast('.').replace('_', ' ').replace(Regex("\\s+"), " ").trim().ifBlank { "Livro sem título" }

    /** "Memórias Póstumas!" → "memorias-postumas" (parte legível do id) */
    fun slug(s: String): String =
        normalize(s).replace(Regex("[^a-z0-9]+"), "-").trim('-').take(40).ifBlank { "livro" }

    /** Monta o livro da biblioteca a partir do que foi lido. */
    fun toBook(
        extracted: ExtractedBook,
        format: BookFileFormat,
        fileName: String,
        bytes: ByteArray,
        hash: String,
        now: Long,
    ): Book {
        val title = extracted.title ?: titleFromFileName(fileName)
        val id = "${slug(title)}-${hash.take(8)}"
        val words = extracted.chapters.sumOf { Chapters.wordCount(it.text) }
        // capa gerada: cor e motivo vêm da impressão digital (o mesmo livro, a mesma capa)
        val hue = (hash.take(4).toInt(16) % 360)
        val motif = CoverMotif.entries[hash[4].digitToInt(16) % CoverMotif.entries.size]
        return Book(
            id = id,
            title = title,
            author = extracted.author ?: "Autor desconhecido",
            category = Category.LITERATURA,
            format = BookFormat.valueOf(format.name),
            fileName = fileName,
            fileSizeKb = (bytes.size / 1024.0).roundToInt().coerceAtLeast(1),
            pages = extracted.pages ?: Chapters.estimatePages(words),
            importedAt = now,
            cover = CoverArt(hue, motif),
            chapters = extracted.chapters.mapIndexed { i, c -> Chapter("$id-c${i + 1}", c.title, Chapters.estimateSec(c.text)) },
            status = BookStatus.NEEDS_NARRATION,
            voice = VoiceId.SANTA,
            speed = 1f,
            favorite = false,
            position = Position(0, 0),
            lastPlayedAt = null,
            completed = false,
            sourceHash = hash,
        )
    }
}
