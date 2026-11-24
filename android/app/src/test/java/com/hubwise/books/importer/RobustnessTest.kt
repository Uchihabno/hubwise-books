package com.hubwise.books.importer

import androidx.test.core.app.ApplicationProvider
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Casos de arquivos reais encontrados na revisão do A3 (cada um reproduzia um defeito). */
@RunWith(RobolectricTestRunner::class)
class RobustnessTest {
    @Before fun setUp() {
        PDFBoxResourceLoader.init(ApplicationProvider.getApplicationContext())
    }

    private fun words(n: Int, w: String = "texto") = List(n) { w }.joinToString(" ")

    /** EPUB mínimo: arquivos (caminho → conteúdo), itens do manifest e spine. */
    private fun epub(files: Map<String, Any>, manifest: String, spine: String, nav: String? = null): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            fun put(name: String, data: ByteArray) { z.putNextEntry(ZipEntry(name)); z.write(data); z.closeEntry() }
            put("mimetype", "application/epub+zip".toByteArray())
            put("META-INF/container.xml", """<container><rootfiles><rootfile full-path="OPS/c.opf"/></rootfiles></container>""".toByteArray())
            val navItem = if (nav != null) """<item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>""" else ""
            put("OPS/c.opf", """<package><metadata><dc:title>T</dc:title></metadata><manifest>$manifest$navItem</manifest><spine>$spine</spine></package>""".toByteArray())
            if (nav != null) put("OPS/nav.xhtml", """<html><body><nav epub:type="toc"><ol>$nav</ol></nav></body></html>""".toByteArray())
            files.forEach { (n, c) -> put(n, if (c is ByteArray) c else c.toString().toByteArray()) }
        }
        return out.toByteArray()
    }

    private fun item(id: String, href: String, type: String = "application/xhtml+xml") = """<item id="$id" href="$href" media-type="$type"/>"""

    @Test fun epub_texto_em_div_e_section_nao_se_perde() {
        val html = "<html><body><h2>Um</h2><div>${words(20, "div")}</div><section>${words(20, "sec")}</section><p>${words(5, "p")}</p>solto ${words(3, "x")}</body></html>"
        val b = EpubReader.read(epub(mapOf("OPS/a.xhtml" to html), item("a", "a.xhtml"), """<itemref idref="a"/>"""))
        val t = b.chapters.single().text
        assertTrue(t.contains("div div") && t.contains("sec sec") && t.contains("solto"))
        assertEquals(5, t.split("\n\n").size) // um parágrafo por bloco: h2, div, section, p e o texto solto
    }

    @Test fun epub_varios_capitulos_no_mesmo_arquivo_por_ancoras() {
        val html = "<html><body><h1 id='c1'>Cap 1</h1><p>${words(40, "um")}</p><h1 id='c2'>Cap 2</h1><p>${words(40, "dois")}</p><h1 id='c3'>Cap 3</h1><p>${words(40, "tres")}</p></body></html>"
        val nav = """<li><a href="a.xhtml#c1">Primeiro</a></li><li><a href="a.xhtml#c2">Segundo</a></li><li><a href="a.xhtml#c3">Terceiro</a></li>"""
        val b = EpubReader.read(epub(mapOf("OPS/a.xhtml" to html), item("a", "a.xhtml"), """<itemref idref="a"/>""", nav))
        assertEquals(listOf("Primeiro", "Segundo", "Terceiro"), b.chapters.map { it.title })
        assertTrue(b.chapters[1].text.contains("dois") && !b.chapters[1].text.contains("tres"))
    }

    @Test fun epub_imagem_na_spine_e_ignorada_e_numeracao_comeca_em_1() {
        val files = mapOf(
            "OPS/capa.jpg" to ByteArray(3000) { (it * 31).toByte() },
            "OPS/a.xhtml" to "<html><body><p>${words(40)}</p></body></html>",
        )
        val manifest = item("img", "capa.jpg", "image/jpeg") + item("a", "a.xhtml")
        val b = EpubReader.read(epub(files, manifest, """<itemref idref="img"/><itemref idref="a"/>"""))
        assertEquals(listOf("Capítulo 1"), b.chapters.map { it.title })
    }

    @Test fun epub_nomes_com_mais_e_porcento() {
        val files = mapOf(
            "OPS/a+b.xhtml" to "<html><body><p>${words(40, "mais")}</p></body></html>",
            "OPS/100%.xhtml" to "<html><body><p>${words(40, "cem")}</p></body></html>",
        )
        val b = EpubReader.read(epub(files, item("a", "a+b.xhtml") + item("b", "100%.xhtml"), """<itemref idref="a"/><itemref idref="b"/>"""))
        assertEquals(2, b.chapters.size)
    }

    @Test fun epub_zip_bomb_nao_estoura_a_memoria() {
        // 30 MB de zeros comprimem para poucos KB; o leitor ignora o arquivo grande demais em vez de carregar
        val bomb = ByteArray(30 * 1024 * 1024)
        val data = epub(mapOf("OPS/a.xhtml" to bomb), item("a", "a.xhtml"), """<itemref idref="a"/>""")
        assertTrue(data.size < 200_000)
        try {
            EpubReader.read(data)
        } catch (e: ImportException) {
            assertEquals(ImportErrorKind.EMPTY, e.kind)
        }
    }

    @Test fun txt_utf16_com_e_sem_marca() {
        val text = "Capítulo 1\n\n${words(40, "ação")}\n\nCapítulo 2\n\n${words(40, "coração")}"
        val bom = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + text.toByteArray(Charsets.UTF_16LE)
        assertTrue(TxtReader.read(bom).chapters[0].text.startsWith("ação"))
        assertTrue(TxtReader.read(text.toByteArray(Charsets.UTF_16LE)).chapters[1].text.contains("coração"))
        assertTrue(TxtReader.read(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + text.toByteArray()).chapters.size == 2)
    }

    @Test fun txt_uma_linha_por_paragrafo_vira_varias_partes() {
        val text = List(2000) { "Esta é uma linha de exemplo com dez palavras ao todo." }.joinToString("\n")
        val ch = TxtReader.read(text.toByteArray()).chapters
        assertTrue(ch.size >= 6) // 20.000 palavras em partes de até 3.000
        assertTrue(ch.all { Chapters.wordCount(it.text) <= Chapters.PART_WORDS })
    }

    @Test fun frases_que_comecam_com_livro_ou_parte_nao_viram_titulo() {
        val text = "Livro mil vezes lido.\n\n${words(40)}\n\nLivro vi o que queria.\n\n${words(40)}\n\nparte civil do processo\n\n${words(40)}"
        assertEquals(listOf("Texto completo"), Chapters.split(text).map { it.title })
    }

    private fun pdf(pages: List<List<String>>, outline: (PDDocument, List<PDPage>) -> Unit = { _, _ -> }): ByteArray =
        PDDocument().use { doc ->
            val ps = pages.map { lines ->
                PDPage().also { p ->
                    doc.addPage(p)
                    PDPageContentStream(doc, p).use { cs ->
                        cs.beginText(); cs.setFont(PDType1Font.HELVETICA, 11f); cs.setLeading(15f); cs.newLineAtOffset(60f, 720f)
                        lines.forEach { cs.showText(it); cs.newLine() }
                        cs.endText()
                    }
                }
            }
            outline(doc, ps)
            ByteArrayOutputStream().also { doc.save(it) }.toByteArray()
        }

    @Test fun pdf_cabecalho_repetido_e_numero_de_pagina_somem() {
        fun page(cap: Int, n: Int) = listOf("CAPITULO $cap - Titulo", "", words(15, "corpo$cap"), words(15, "corpo$cap"), "", "$n")
        val data = pdf(listOf(page(1, 1), page(1, 2), page(1, 3), page(2, 4), page(2, 5), page(2, 6)))
        val b = PdfReader.read(data)
        assertEquals(2, b.chapters.size)
        assertFalse(Regex("\\b[1-6]\\b").containsMatchIn(b.chapters[0].text)) // números de página não entram no texto
    }

    @Test fun pdf_marcadores_aninhados() {
        val data = pdf(List(4) { i -> val w = "pagina" + "ABCD"[i]; listOf(words(12, w), words(12, w), words(12, w)) }) { doc, ps ->
            val root = PDDocumentOutline()
            doc.documentCatalog.documentOutline = root
            val livro = PDOutlineItem().apply { title = "Livro"; setDestination(ps[0]) }
            root.addLast(livro)
            ps.forEachIndexed { i, p -> livro.addLast(PDOutlineItem().apply { title = "Parte ${i + 1}"; setDestination(p) }) }
        }
        assertEquals(listOf("Parte 1", "Parte 2", "Parte 3", "Parte 4"), PdfReader.read(data).chapters.map { it.title })
    }

    @Test fun pdf_palavra_cortada_na_virada_de_pagina() {
        assertEquals("fim da pala" + "vra seguinte", PdfReader.joinPages(listOf("fim da pala-", "vra seguinte")))
    }
}
