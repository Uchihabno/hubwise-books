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
import java.io.File
import java.security.MessageDigest
import kotlin.math.roundToInt

/*
 * Funções puras da importação: descobrir o formato, ler, e montar o
 * Book que vai para a biblioteca. Testado em ReadersTest.
 */
object Importer {
    /** PDF e EPUB são lidos do disco aos poucos; acima disso, "Arquivo grande demais" */
    const val MAX_BYTES = 100L * 1024 * 1024

    /** Primeiros bytes do arquivo (para reconhecer PDF/EPUB sem extensão). */
    fun header(file: File, size: Int = 512): ByteArray =
        file.inputStream().use { input -> ByteArray(size).let { b -> val n = input.read(b); if (n <= 0) ByteArray(0) else b.copyOf(n) } }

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

    /** Para os testes: lê a partir de bytes (o app usa o arquivo). */
    fun read(fileName: String, bytes: ByteArray): Pair<BookFileFormat, ExtractedBook> {
        val tmp = File.createTempFile("import", ".tmp")
        return try {
            tmp.writeBytes(bytes)
            read(fileName, tmp)
        } finally {
            tmp.delete()
        }
    }

    /** Lê o arquivo no formato detectado (lança ImportException). */
    fun read(fileName: String, file: File): Pair<BookFileFormat, ExtractedBook> {
        if (file.length() == 0L) throw ImportException(ImportErrorKind.EMPTY)
        val format = detectFormat(fileName, header(file)) ?: throw ImportException(ImportErrorKind.UNSUPPORTED)
        val limit = if (format == BookFileFormat.TXT) TxtReader.MAX_BYTES else MAX_BYTES
        if (file.length() > limit) throw ImportException(ImportErrorKind.TOO_LARGE)
        val book = when (format) {
            BookFileFormat.TXT -> TxtReader.read(file.readBytes())
            BookFileFormat.EPUB -> EpubReader.read(file)
            BookFileFormat.PDF -> PdfReader.read(file).let { it.copy(cover = it.cover ?: pdfFirstPage(file)) }
        }
        if (book.chapters.isEmpty()) throw ImportException(ImportErrorKind.EMPTY)
        return format to book
    }

    /** UX 2.0: só a capa do arquivo (EPUB: a do arquivo; PDF: a 1ª página; TXT: nenhuma) */
    fun coverOnly(fileName: String, file: File): ByteArray? = runCatching {
        when (detectFormat(fileName, header(file))) {
            BookFileFormat.EPUB -> EpubReader.coverOnly(file)
            BookFileFormat.PDF -> pdfFirstPage(file)
            else -> null
        }
    }.getOrNull()

    /**
     * UX 2.0 · capa de PDF = a 1ª página desenhada como imagem (quase sempre é a capa).
     * Usa o leitor de PDF do próprio Android; se não der (PDF estranho), fica a capa gerada.
     */
    fun pdfFirstPage(file: File): ByteArray? = runCatching {
        android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            android.graphics.pdf.PdfRenderer(fd).use { pdf ->
                if (pdf.pageCount == 0) return null
                pdf.openPage(0).use { page ->
                    val h = 900
                    val w = (page.width * h / page.height.coerceAtLeast(1)).coerceIn(1, 1400)
                    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    java.io.ByteArrayOutputStream().use { out ->
                        bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out)
                        bmp.recycle()
                        out.toByteArray()
                    }
                }
            }
        }
    }.getOrNull()

    /** Impressão digital do arquivo: o mesmo arquivo importado de novo é reconhecido. */
    fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    /** Mesma impressão digital, lendo o arquivo em partes (não carrega tudo na memória). */
    fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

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
        sizeBytes: Long,
        hash: String,
        now: Long,
        voice: VoiceId = VoiceId.FABER,
        speed: Float = 1f,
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
            fileSizeKb = (sizeBytes / 1024.0).roundToInt().coerceAtLeast(1),
            pages = extracted.pages ?: Chapters.estimatePages(words),
            importedAt = now,
            cover = CoverArt(hue, motif),
            chapters = extracted.chapters.mapIndexed { i, c -> Chapter("$id-c${i + 1}", c.title, Chapters.estimateSec(c.text), c.part, c.front) },
            // A4b: a voz gera na hora, então o livro importado já nasce pronto para ouvir
            status = BookStatus.READY,
            voice = voice,
            speed = speed,
            favorite = false,
            position = Position(0, 0),
            lastPlayedAt = null,
            completed = false,
            sourceHash = hash,
        )
    }
}
