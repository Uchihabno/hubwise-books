package com.hubwise.books.importer

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.text.PDFTextStripper

/*
 * Leitor de PDF com o PdfBox-Android (licença Apache 2.0).
 * Capítulos, em ordem de preferência:
 * 1. marcadores (bookmarks) do PDF, se houver 2 ou mais;
 * 2. títulos no texto ("Capítulo I"...), como no TXT;
 * 3. blocos de 10 páginas.
 * PDF de imagens (escaneado) quase não tem texto: vira erro SCANNED.
 * Antes de usar, o app chama PDFBoxResourceLoader.init(context).
 */
object PdfReader {
    /** abaixo disso, em média por página, consideramos "PDF de imagens" */
    private const val MIN_CHARS_PER_PAGE = 20
    private const val PAGES_PER_PART = 10

    fun read(bytes: ByteArray): ExtractedBook {
        val doc = try {
            PDDocument.load(bytes)
        } catch (e: InvalidPasswordException) {
            throw ImportException(ImportErrorKind.PROTECTED, e)
        } catch (e: Exception) {
            throw ImportException(ImportErrorKind.CORRUPTED, e)
        }
        doc.use {
            if (doc.isEncrypted && !doc.currentAccessPermission.canExtractContent()) {
                throw ImportException(ImportErrorKind.PROTECTED)
            }
            val pageCount = doc.numberOfPages
            if (pageCount == 0) throw ImportException(ImportErrorKind.EMPTY)

            // texto de cada página
            val stripper = PDFTextStripper()
            val pages = (1..pageCount).map { n ->
                stripper.startPage = n
                stripper.endPage = n
                stripper.getText(doc)
            }
            val totalChars = pages.sumOf { p -> p.count { !it.isWhitespace() } }
            if (totalChars == 0 || totalChars / pageCount < MIN_CHARS_PER_PAGE) {
                throw ImportException(ImportErrorKind.SCANNED)
            }

            val info = doc.documentInformation
            val title = info?.title?.trim()?.ifBlank { null }
            val author = info?.author?.trim()?.ifBlank { null }

            val chapters = byOutline(doc, pages)
                // títulos são procurados linha a linha ANTES de juntar as linhas dos parágrafos
                ?: Chapters.split(pages.joinToString("\n\n"), "Parte").takeIf { it.size > 1 }
                    ?.map { it.copy(text = Chapters.joinPdfLines(it.text)) }
                ?: byPages(pages)
            return ExtractedBook(title, author, chapters, pages = pageCount)
        }
    }

    /** Capítulos pelos marcadores de primeiro nível (página inicial de cada um). */
    private fun byOutline(doc: PDDocument, pages: List<String>): List<RawChapter>? {
        val outline = doc.documentCatalog?.documentOutline ?: return null
        val marks = mutableListOf<Pair<String, Int>>()
        var item: PDOutlineItem? = outline.firstChild
        while (item != null) {
            val page = runCatching { item.findDestinationPage(doc) }.getOrNull()
            val index = page?.let { doc.pages.indexOf(it) } ?: -1
            val t = item.title?.trim().orEmpty()
            if (index >= 0 && t.isNotEmpty()) marks += t to index
            item = item.nextSibling
        }
        val sorted = marks.distinctBy { it.second }.sortedBy { it.second }
        if (sorted.size < 2) return null
        val chapters = sorted.mapIndexed { i, (t, start) ->
            val end = sorted.getOrNull(i + 1)?.second ?: pages.size
            RawChapter(t, Chapters.joinPdfLines(pages.subList(start, end).joinToString("\n\n")))
        }.filter { Chapters.wordCount(it.text) >= Chapters.MIN_CHAPTER_WORDS }
        return chapters.takeIf { it.size >= 2 }
    }

    private fun byPages(pages: List<String>): List<RawChapter> =
        pages.chunked(PAGES_PER_PART).mapIndexed { i, chunk ->
            val from = i * PAGES_PER_PART + 1
            val to = from + chunk.size - 1
            RawChapter(if (from == to) "Página $from" else "Páginas $from–$to", Chapters.joinPdfLines(chunk.joinToString("\n\n")))
        }.filter { Chapters.wordCount(it.text) > 0 }
}
