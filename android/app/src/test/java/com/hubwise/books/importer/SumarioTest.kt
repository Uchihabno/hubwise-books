package com.hubwise.books.importer

import com.hubwise.books.domain.Chapter
import com.hubwise.books.domain.Position
import com.hubwise.books.domain.chapterGroups
import com.hubwise.books.domain.firstMainChapter
import com.hubwise.books.domain.mainChapterCount
import com.hubwise.books.narration.Sentences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private fun sumWords(n: Int, w: String) = List(n) { w }.joinToString(" ")
private fun sumPage(h: String?, body: String) = "<html><body>${h?.let { "<h1>$it</h1>" } ?: ""}<p>$body</p></body></html>"

/** o livro do Bruno, em miniatura: capa, dedicatória, prólogo em 2 arquivos, partes, epílogo */
internal fun sumarioEpub(): ByteArray {
    val words = ::sumWords
    val page = ::sumPage
    run {
        val files = linkedMapOf(
            "capa.xhtml" to page(null, "Capa"),
            "dedic.xhtml" to page(null, words(35, "dedicado")),
            "prologo.xhtml" to page("Prólogo", words(40, "prologo")),
            "depois.xhtml" to page("Vinte e oito anos depois", words(40, "depois")),
            "p1.xhtml" to page("PRIMEIRA PARTE", ""),
            "c1.xhtml" to page("1", words(40, "um")),
            "c2.xhtml" to page("2", words(40, "dois")),
            "p2.xhtml" to page("SEGUNDA PARTE", ""),
            "c3.xhtml" to page("3", words(40, "tres")),
            "epi.xhtml" to page("Epílogo", words(40, "fim")),
        )
        val toc = listOf("prologo" to "Prólogo", "p1" to "PRIMEIRA PARTE", "c1" to "1", "c2" to "2", "p2" to "SEGUNDA PARTE", "c3" to "3", "epi" to "Epílogo")
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            fun put(name: String, data: String) { z.putNextEntry(ZipEntry(name)); z.write(data.toByteArray()); z.closeEntry() }
            put("mimetype", "application/epub+zip")
            put("META-INF/container.xml", """<container><rootfiles><rootfile full-path="OPS/c.opf"/></rootfiles></container>""")
            val manifest = files.keys.joinToString("") { """<item id="${it.substringBefore('.')}" href="$it" media-type="application/xhtml+xml"/>""" } +
                """<item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>"""
            val spine = files.keys.joinToString("") { """<itemref idref="${it.substringBefore('.')}"/>""" }
            put("OPS/c.opf", """<package><metadata><dc:title>T</dc:title></metadata><manifest>$manifest</manifest><spine>$spine</spine></package>""")
            put("OPS/nav.xhtml", """<html><body><nav epub:type="toc"><ol>${toc.joinToString("") { (f, t) -> """<li><a href="$f.xhtml">$t</a></li>""" }}</ol></nav></body></html>""")
            files.forEach { (n, c) -> put("OPS/$n", c) }
        }
        return out.toByteArray()
    }
}

/** MEL-03: capítulos como no sumário do EPUB (partes, começo do livro, páginas fora do sumário). */
@RunWith(RobolectricTestRunner::class)
class SumarioTest {
    private fun words(n: Int, w: String) = sumWords(n, w)
    private fun page(h: String?, body: String) = sumPage(h, body)
    private fun book() = sumarioEpub()

    @Test fun capitulos_seguem_o_sumario() {
        val ch = EpubReader.read(book()).chapters
        assertEquals(listOf("Abertura", "Prólogo", "1", "2", "3", "Epílogo"), ch.map { it.title })
        assertEquals(listOf(true, false, false, false, false, false), ch.map { it.front })
        assertEquals(listOf(null, null, "PRIMEIRA PARTE", "PRIMEIRA PARTE", "SEGUNDA PARTE", null), ch.map { it.part })
        // a página fora do sumário ("Vinte e oito anos depois") continua o Prólogo, não vira capítulo
        assertTrue(ch[1].text.contains("depois depois"))
    }

    @Test fun nomes_e_grupos_na_tela() {
        val raw = EpubReader.read(book()).chapters
        val chapters = raw.mapIndexed { i, c -> Chapter("c$i", c.title, 60, c.part, c.front) }
        assertEquals("Capítulo 1", chapters[2].displayTitle)
        assertEquals("Capítulo 1 · Primeira Parte", chapters[2].fullTitle)
        assertEquals("Prólogo", chapters[1].fullTitle)
        assertEquals(5, mainChapterCount(chapters))
        assertEquals(1, firstMainChapter(chapters))
        val groups = chapterGroups(chapters)
        assertEquals(listOf("Início do livro", null, "Primeira Parte", "Segunda Parte", null), groups.map { it.label })
        assertEquals(listOf(listOf(0), listOf(1), listOf(2, 3), listOf(4), listOf(5)), groups.map { it.indices })
    }

    @Test fun sumario_que_cobre_pouco_do_livro_mantem_a_divisao_por_arquivo() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            fun put(name: String, data: String) { z.putNextEntry(ZipEntry(name)); z.write(data.toByteArray()); z.closeEntry() }
            put("mimetype", "application/epub+zip")
            put("META-INF/container.xml", """<container><rootfiles><rootfile full-path="OPS/c.opf"/></rootfiles></container>""")
            val names = listOf("a", "b", "c", "d")
            put("OPS/c.opf", """<package><metadata><dc:title>T</dc:title></metadata><manifest>${names.joinToString("") { """<item id="$it" href="$it.xhtml" media-type="application/xhtml+xml"/>""" }}<item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/></manifest><spine>${names.joinToString("") { """<itemref idref="$it"/>""" }}</spine></package>""")
            put("OPS/nav.xhtml", """<html><body><nav epub:type="toc"><ol><li><a href="a.xhtml">Começo</a></li></ol></nav></body></html>""")
            names.forEach { put("OPS/$it.xhtml", page(null, words(40, it))) }
        }
        val ch = EpubReader.read(out.toByteArray()).chapters
        assertEquals(4, ch.size)
        assertTrue(ch.none { it.front || it.part != null })
    }

    @Test fun estrutura_mudou_compara_titulos_partes_e_comeco() {
        val old = listOf(Chapter("a", "Prólogo", 1), Chapter("b", "1", 1))
        assertFalse(Restructure.changed(old, listOf(RawChapter("Prólogo", "x"), RawChapter("1", "y"))))
        assertTrue(Restructure.changed(old, listOf(RawChapter("Prólogo", "x"), RawChapter("1", "y", part = "PARTE"))))
        assertTrue(Restructure.changed(old, listOf(RawChapter("Prólogo", "x"))))
    }

    @Test fun progresso_vai_para_o_mesmo_ponto_do_texto() {
        val p1 = "Primeira frase do prologo aqui. Segunda frase vem depois."
        val extra = "Vinte e oito anos depois a cidade mudou. Ninguem lembrava."
        // antes: Abertura(0) · Prólogo(1) · "Vinte e oito anos depois"(2) · 1(3); parado no 2º trecho do arquivo "depois"
        val oldChapters = listOf("Abertura", "Prólogo", "Vinte e oito anos depois", "1").mapIndexed { i, t -> Chapter("o$i", t, 60) }
        val newRaw = listOf(
            RawChapter("Abertura", "dedicado", front = true),
            RawChapter("Prólogo", "$p1\n\n$extra"),
            RawChapter("1", "Capitulo um começa. E continua.", part = "PRIMEIRA PARTE"),
        )
        val newChapters = newRaw.mapIndexed { i, c -> Chapter("n$i", c.title, 60, c.part, c.front) }
        val oldText = extra
        val oldSentence = 1
        val pos = Restructure.position(Position(2, 10, oldSentence), oldChapters, oldText, newRaw, newChapters)
        assertEquals(1, pos.chapterIndex)
        val parts = Sentences.split(newRaw[1].text)
        assertEquals(Sentences.split(extra)[oldSentence], parts[pos.sentence])
    }

    @Test fun sem_texto_antigo_usa_a_proporcao_do_livro() {
        // antes: 4 capítulos de 100 s, parado no fim do 3º (300 s de 400 = 75%)
        val oldChapters = List(4) { Chapter("o$it", "Capítulo ${it + 1}", 100) }
        val newRaw = listOf(
            RawChapter("Abertura", "x", front = true),
            RawChapter("1", "Um um.\n\nDois dois.\n\nTres tres.\n\nQuatro quatro."),
            RawChapter("2", "Cinco cinco.\n\nSeis seis.\n\nSete sete.\n\nOito oito."),
        )
        val newChapters = listOf(Chapter("a", "Abertura", 0, front = true), Chapter("b", "1", 200), Chapter("c", "2", 200))
        val pos = Restructure.position(Position(2, 100, 3), oldChapters, null, newRaw, newChapters)
        assertEquals(2, pos.chapterIndex) // 75% de 400 s = 300 s → 2º capítulo novo, na metade
        assertTrue(Sentences.split(newRaw[2].text)[pos.sentence].startsWith("Seis"))
        // quem não começou continua no início
        assertEquals(Position(0, 0), Restructure.position(Position(0, 0, 0), oldChapters, null, newRaw, newChapters))
    }

    @Test fun posicao_antiga_so_em_segundos_vira_trecho() {
        val text = "Um um um.\n\nDois dois dois.\n\nTres tres tres.\n\nQuatro quatro quatro."
        val oldChapters = listOf(Chapter("o0", "Cap", 100))
        val newRaw = listOf(RawChapter("Prólogo", "abertura nova da obra aqui antes.\n\n$text"))
        val newChapters = listOf(Chapter("n0", "Prólogo", 120))
        // 50 s de 100 s, sem trecho salvo: metade dos 4 trechos = 3º trecho ("Tres")
        val pos = Restructure.position(Position(0, 50, 0), oldChapters, text, newRaw, newChapters)
        assertTrue(Sentences.split(newRaw[0].text)[pos.sentence].startsWith("Tres"))
    }

    @Test fun parte_em_caixa_alta_vira_titulo() {
        assertEquals("Primeira Parte", com.hubwise.books.domain.partLabel("PRIMEIRA PARTE"))
        assertEquals("Livro um", com.hubwise.books.domain.partLabel("Livro um"))
        assertNull(Chapter("x", "1", 1).part)
    }

    private fun epubOf(files: List<Pair<String, String>>, toc: List<Pair<String, String>>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            fun put(name: String, data: String) { z.putNextEntry(ZipEntry(name)); z.write(data.toByteArray()); z.closeEntry() }
            put("mimetype", "application/epub+zip")
            put("META-INF/container.xml", """<container><rootfiles><rootfile full-path="OPS/c.opf"/></rootfiles></container>""")
            val manifest = files.joinToString("") { """<item id="${it.first}" href="${it.first}.xhtml" media-type="application/xhtml+xml"/>""" } +
                """<item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>"""
            val spine = files.joinToString("") { """<itemref idref="${it.first}"/>""" }
            put("OPS/c.opf", """<package><metadata><dc:title>T</dc:title></metadata><manifest>$manifest</manifest><spine>$spine</spine></package>""")
            put("OPS/nav.xhtml", """<html><body><nav epub:type="toc"><ol>${toc.joinToString("") { (f, t) -> """<li><a href="$f.xhtml">$t</a></li>""" }}</ol></nav></body></html>""")
            files.forEach { (n, c) -> put("OPS/$n.xhtml", c) }
        }
        return out.toByteArray()
    }

    @Test fun epigrafe_parte_com_texto_romanos_e_creditos_no_fim() {
        val files = listOf(
            "epi" to page(null, words(10, "verso")),
            "p1" to page("Parte I", words(40, "epigrafe")),
            "c1" to page("I", words(40, "um")),
            "p2" to page("O SEGUNDO ATO", ""),
            "c2" to page("II", words(40, "dois")),
            "cred" to page("Créditos", words(40, "editora")),
        )
        val toc = listOf("epi" to "Epígrafe", "p1" to "Parte I", "c1" to "I", "p2" to "O SEGUNDO ATO", "c2" to "II", "cred" to "Créditos")
        val ch = EpubReader.read(epubOf(files, toc)).chapters
        // a epígrafe curta some; a página da parte com texto fica como trecho da própria parte
        assertEquals(listOf("Parte I", "I", "II", "Créditos"), ch.map { it.title })
        assertEquals(listOf("Parte I", "Parte I", "O SEGUNDO ATO", "O SEGUNDO ATO"), ch.map { it.part })
        assertTrue(ch.none { it.front }) // créditos no fim não viram "Início do livro"
    }
}
