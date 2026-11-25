package com.hubwise.books.importer

import androidx.test.core.app.ApplicationProvider
import com.hubwise.books.domain.BookStatus
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Leitores reais com os arquivos de exemplo (Robolectric por causa do PdfBox). */
@RunWith(RobolectricTestRunner::class)
class ReadersTest {
    @Before fun setUp() {
        PDFBoxResourceLoader.init(ApplicationProvider.getApplicationContext())
    }

    private val titles = Samples.CHAPTERS.map { it.first }

    private fun expectError(kind: ImportErrorKind, block: () -> Unit) {
        try {
            block()
            fail("esperava $kind")
        } catch (e: ImportException) {
            assertEquals(kind, e.kind)
        }
    }

    @Test fun txt_utf8() {
        val (fmt, b) = Importer.read("conto.txt", Samples.txt().toByteArray())
        assertEquals(BookFileFormat.TXT, fmt)
        assertEquals(titles, b.chapters.map { it.title })
        assertTrue(b.chapters[0].text.contains("chave de ferro"))
    }

    @Test fun txt_windows_1252_mantem_acentos() {
        val bytes = Samples.txt().toByteArray(charset("windows-1252"))
        val b = TxtReader.read(bytes)
        assertTrue(b.chapters[1].text.contains("não havia livros"))
        assertEquals("Capítulo II – A sala dos sons", b.chapters[1].title)
    }

    @Test fun txt_vazio() = expectError(ImportErrorKind.EMPTY) { Importer.read("vazio.txt", "  \n\n ".toByteArray()) }

    @Test fun epub3_com_sumario_nav() {
        val (fmt, b) = Importer.read("livro.epub", Samples.epub())
        assertEquals(BookFileFormat.EPUB, fmt)
        assertEquals(Samples.TITLE, b.title)
        assertEquals(Samples.AUTHOR, b.author)
        assertEquals(titles, b.chapters.map { it.title }) // capa curta foi descartada
        assertTrue(b.chapters[2].text.contains("cachorro leitor"))
    }

    @Test fun epub2_com_toc_ncx() {
        assertEquals(titles, EpubReader.read(Samples.epub(epub2 = true)).chapters.map { it.title })
    }

    @Test fun epub_com_drm() = expectError(ImportErrorKind.PROTECTED) { EpubReader.read(Samples.epub(drm = true)) }

    @Test fun epub_corrompido() = expectError(ImportErrorKind.CORRUPTED) { Importer.read("quebrado.epub", Samples.epub().copyOf(300)) }

    @Test fun pdf_com_marcadores() {
        val (fmt, b) = Importer.read("livro.pdf", Samples.pdf())
        assertEquals(BookFileFormat.PDF, fmt)
        assertEquals(Samples.TITLE, b.title)
        assertEquals(4, b.pages)
        assertEquals(titles, b.chapters.map { it.title })
        assertTrue(b.chapters[0].text.contains("chave de ferro com uma etiqueta amarela")) // linhas juntadas
    }

    @Test fun pdf_sem_marcadores_usa_titulos_do_texto() {
        val b = PdfReader.read(Samples.pdf(bookmarks = false))
        assertEquals(titles, b.chapters.map { it.title })
    }

    @Test fun pdf_escaneado() = expectError(ImportErrorKind.SCANNED) { PdfReader.read(Samples.pdf(scanned = true)) }

    @Test fun pdf_corrompido() = expectError(ImportErrorKind.CORRUPTED) { PdfReader.read("%PDF-1.4 lixo".toByteArray()) }

    @Test fun formato_nao_suportado() {
        expectError(ImportErrorKind.UNSUPPORTED) { Importer.read("livro.docx", "PK...".toByteArray()) }
        assertEquals(BookFileFormat.PDF, Importer.detectFormat("sem-extensao", Samples.pdf()))
        assertEquals(BookFileFormat.EPUB, Importer.detectFormat("sem-extensao", Samples.epub()))
        assertNull(Importer.detectFormat("foto.jpg", ByteArray(10)))
    }

    @Test fun monta_o_livro_da_biblioteca() {
        val bytes = Samples.epub()
        val (fmt, b) = Importer.read("x.epub", bytes)
        val hash = Importer.sha256(bytes)
        val book = Importer.toBook(b, fmt, "x.epub", bytes.size.toLong(), hash, now = 5L)
        assertTrue(book.id.startsWith("a-biblioteca-da-rua-das-flores-"))
        assertEquals(BookStatus.READY, book.status) // A4b: nasce pronto para ouvir
        assertEquals(3, book.chapters.size)
        assertTrue(book.chapters.all { it.durationSec > 0 })
        assertEquals(hash, book.sourceHash)
        assertEquals(book, Importer.toBook(b, fmt, "x.epub", bytes.size.toLong(), hash, now = 5L)) // mesmo arquivo, mesmo resultado
        assertEquals("Dom Casmurro (1899)", Importer.titleFromFileName("Dom_Casmurro  (1899).pdf"))
        assertEquals("memorias-postumas", Importer.slug("Memórias Póstumas!"))
    }
}
