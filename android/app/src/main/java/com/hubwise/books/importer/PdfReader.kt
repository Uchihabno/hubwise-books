package com.hubwise.books.importer

import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineNode
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File

/*
 * Leitor de PDF com o PdfBox-Android (licença Apache 2.0).
 * Capítulos, em ordem de preferência:
 * 1. marcadores (bookmarks) do PDF: o 1º nível com 2 ou mais itens;
 * 2. títulos no texto ("Capítulo I"...), como no TXT;
 * 3. blocos de 10 páginas.
 * Antes de separar: tira cabeçalhos/rodapés repetidos e números de página.
 * PDF de imagens (escaneado) quase não tem texto: vira erro SCANNED.
 * O arquivo é aberto direto do disco, com dados temporários em arquivo
 * (não na memória), para livros grandes não estourarem o celular.
 * Antes de usar, o app chama PDFBoxResourceLoader.init(context).
 */
object PdfReader {
    /** abaixo disso, em média por página, consideramos "PDF de imagens" */
    private const val MIN_CHARS_PER_PAGE = 20
    private const val PAGES_PER_PART = 10

    /** Para os testes: lê a partir de bytes (o app usa o arquivo). */
    fun read(bytes: ByteArray): ExtractedBook {
        val tmp = File.createTempFile("pdf", ".pdf")
        return try {
            tmp.writeBytes(bytes)
            read(tmp)
        } finally {
            tmp.delete()
        }
    }

    fun read(file: File): ExtractedBook {
        val doc = try {
            PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly())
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
            val rawPages = (1..pageCount).map { n ->
                stripper.startPage = n
                stripper.endPage = n
                stripper.getText(doc)
            }
            val totalChars = rawPages.sumOf { p -> p.count { !it.isWhitespace() } }
            if (totalChars / pageCount < MIN_CHARS_PER_PAGE) throw ImportException(ImportErrorKind.SCANNED)
            val pages = stripHeadersAndFooters(rawPages)

            val info = doc.documentInformation
            val title = info?.title?.trim()?.ifBlank { null }
            val author = info?.author?.trim()?.ifBlank { null }

            val chapters = byOutline(doc, pages)
                // títulos são procurados linha a linha ANTES de juntar as linhas dos parágrafos
                ?: Chapters.split(joinPages(pages), "Parte").takeIf { it.size > 1 }
                    ?.map { it.copy(text = Chapters.joinPdfLines(it.text)) }
                ?: byPages(pages)
            return ExtractedBook(title, author, chapters, pages = pageCount)
        }
    }

    /**
     * Junta páginas: palavra cortada com hífen no fim de uma página continua
     * na seguinte (sem quebra de parágrafo no meio).
     */
    internal fun joinPages(pages: List<String>): String {
        val sb = StringBuilder()
        pages.forEach { p ->
            val text = p.trim()
            if (sb.isNotEmpty()) sb.append(if (Regex("\\p{L}-$").containsMatchIn(sb)) "" else "\n\n")
            if (sb.endsWith("-") && text.firstOrNull()?.isLowerCase() == true) sb.setLength(sb.length - 1)
            sb.append(text)
        }
        return sb.toString()
    }

    /**
     * Remove de cada página:
     * - linhas que são só número (número de página);
     * - a 1ª ou a última linha quando ela se repete (ignorando números) em
     *   metade ou mais das páginas — cabeçalho e rodapé do livro —, a não
     *   ser que seja um título de capítulo.
     */
    internal fun stripHeadersAndFooters(pages: List<String>): List<String> {
        fun key(line: String) = line.replace(Regex("\\d+"), "#").trim().lowercase()
        val lines = pages.map { p -> p.lines().map { it.trim() }.filter { it.isNotEmpty() } }
        val repeated = if (pages.size >= 3) {
            val edges = lines.flatMap { l -> listOfNotNull(l.firstOrNull(), l.lastOrNull()).map(::key).distinct() }
            edges.groupingBy { it }.eachCount().filter { it.value >= pages.size / 2.0 }.keys
        } else {
            emptySet()
        }
        return lines.map { l ->
            l.filterIndexed { i, line ->
                val edge = i == 0 || i == l.lastIndex
                // título de capítulo repetido no topo de cada página NÃO sai: ele marca o capítulo
                // (os repetidos seguidos são juntados depois, em Chapters.split)
                !(line.matches(Regex("\\d{1,4}")) || (edge && key(line) in repeated && !Chapters.isHeading(line)))
            }.joinToString("\n")
        }
    }

    /** Capítulos pelos marcadores: o primeiro nível que tenha 2 ou mais itens com página. */
    private fun byOutline(doc: PDDocument, pages: List<String>): List<RawChapter>? {
        val outline = doc.documentCatalog?.documentOutline ?: return null
        var level: List<PDOutlineNode> = listOf(outline)
        repeat(3) { // até 3 níveis de profundidade
            val marks = level.flatMap { node -> node.children().toList() }.mapNotNull { item ->
                val page = runCatching { item.findDestinationPage(doc) }.getOrNull()
                val index = page?.let { doc.pages.indexOf(it) } ?: -1
                val t = item.title?.trim().orEmpty()
                if (index >= 0 && t.isNotEmpty()) t to index else null
            }
            val sorted = marks.distinctBy { it.second }.sortedBy { it.second }
            if (sorted.size >= 2) {
                val chapters = sorted.mapIndexed { i, (t, start) ->
                    val end = sorted.getOrNull(i + 1)?.second ?: pages.size
                    RawChapter(t, Chapters.joinPdfLines(joinPages(pages.subList(start, end))))
                }.filter { Chapters.wordCount(it.text) >= Chapters.MIN_CHAPTER_WORDS }
                if (chapters.size >= 2) return chapters
            }
            level = level.flatMap { node -> node.children().toList() }
            if (level.isEmpty()) return null
        }
        return null
    }

    private fun byPages(pages: List<String>): List<RawChapter> =
        pages.chunked(PAGES_PER_PART).mapIndexed { i, chunk ->
            val from = i * PAGES_PER_PART + 1
            val to = from + chunk.size - 1
            RawChapter(if (from == to) "Página $from" else "Páginas $from–$to", Chapters.joinPdfLines(joinPages(chunk)))
        }.filter { Chapters.wordCount(it.text) > 0 }
}
