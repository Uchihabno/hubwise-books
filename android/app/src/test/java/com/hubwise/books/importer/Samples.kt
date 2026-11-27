package com.hubwise.books.importer

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Arquivos de exemplo gerados por código para os testes (e para o PO
 * testar no celular). O conto "A biblioteca da Rua das Flores" foi
 * escrito para o projeto.
 */
object Samples {
    const val TITLE = "A biblioteca da Rua das Flores"
    const val AUTHOR = "Equipe HubWise"

    val CHAPTERS = listOf(
        "Capítulo I – A chave" to listOf(
            "Na esquina da Rua das Flores existia uma biblioteca que abria só às quintas-feiras. Ninguém sabia quem a mantinha, mas toda semana as prateleiras amanheciam arrumadas e com cheiro de café.",
            "Helena tinha doze anos quando encontrou, debaixo do tapete da entrada, uma chave de ferro com uma etiqueta amarela. Na etiqueta, com letra caprichada, estava escrito: para quem gosta de ouvir histórias.",
            "Ela guardou a chave no bolso do casaco e voltou para casa pensando em portas, fechaduras e no tipo de história que alguém esconderia atrás delas.",
        ),
        "Capítulo II – A sala dos sons" to listOf(
            "Na quinta seguinte, Helena chegou antes de todos. Ao fundo do corredor havia uma porta baixa, pintada de azul, que ela nunca tinha notado. A chave girou sem esforço.",
            "Lá dentro não havia livros, e sim pequenas caixas de madeira. Cada caixa, quando aberta, contava em voz baixa a história escrita na tampa. Uma falava de navios, outra de cozinheiras famosas, outra de um cachorro que aprendeu a ler.",
            "Helena passou a tarde inteira sentada no chão, de olhos fechados, ouvindo. Pela primeira vez percebeu que uma boa história não precisa ser lida para ser vivida.",
        ),
        "Capítulo III – O empréstimo" to listOf(
            "Quando o relógio da praça bateu seis horas, uma senhora de cabelos brancos apareceu na porta azul e sorriu. Disse que a sala estava esperando alguém que tivesse paciência para escutar.",
            "A senhora explicou que as caixas podiam ser levadas para casa, desde que voltassem na quinta seguinte com uma história nova dentro. Helena escolheu a caixa do cachorro leitor e prometeu cuidar dela.",
            "Naquela noite, antes de dormir, ela contou para a irmã menor a história do cachorro. E, sem perceber, inventou um final diferente, que a caixa guardou com todo o cuidado.",
        ),
    )

    fun txt(): String = buildString {
        appendLine(TITLE)
        appendLine(AUTHOR)
        appendLine()
        CHAPTERS.forEach { (t, ps) ->
            appendLine(t)
            appendLine()
            ps.forEach { appendLine(it); appendLine() }
        }
    }

    /** EPUB 3 com sumário (nav), capa sem texto e um arquivo de créditos curto. */
    /** cover: como o EPUB declara a capa — "property" (EPUB 3), "meta" (EPUB 2), "guide" ou "name" (só o nome do arquivo) */
    fun epub(drm: Boolean = false, epub2: Boolean = false, cover: String? = null, coverImage: ByteArray = jpeg()): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            // o "mimetype" vem primeiro e sem compressão (regra do EPUB)
            val mime = "application/epub+zip".toByteArray()
            z.putNextEntry(ZipEntry("mimetype").apply {
                method = ZipEntry.STORED; size = mime.size.toLong(); compressedSize = size
                crc = CRC32().apply { update(mime) }.value
            })
            z.write(mime); z.closeEntry()
            fun put(name: String, text: String) {
                z.putNextEntry(ZipEntry(name)); z.write(text.toByteArray()); z.closeEntry()
            }
            put("META-INF/container.xml", """<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>""")
            if (drm) put("META-INF/encryption.xml", """<encryption><EncryptedData><CipherData><CipherReference URI="OEBPS/Text/c1.xhtml"/></CipherData></EncryptedData></encryption>""")
            val items = CHAPTERS.indices.joinToString("") { """<item id="c${it + 1}" href="Text/c${it + 1}.xhtml" media-type="application/xhtml+xml"/>""" }
            val spine = CHAPTERS.indices.joinToString("") { """<itemref idref="c${it + 1}"/>""" }
            val navItem = if (epub2) """<item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>""" else """<item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>"""
            fun putBytes(name: String, bytes: ByteArray) {
                z.putNextEntry(ZipEntry(name)); z.write(bytes); z.closeEntry()
            }
            val imgName = if (cover == "name") "Images/cover-art.jpg" else "Images/i1.jpg"
            val imgItem = when (cover) {
                null -> ""
                "property" -> """<item id="img1" href="$imgName" media-type="image/jpeg" properties="cover-image"/>"""
                else -> """<item id="img1" href="$imgName" media-type="image/jpeg"/>"""
            } + if (cover != null) """<item id="img2" href="Images/outra.jpg" media-type="image/jpeg"/>""" else ""
            val meta = if (cover == "meta") """<meta name="cover" content="img1"/>""" else ""
            val guide = if (cover == "guide") """<guide><reference type="cover" href="Text/cover.xhtml"/></guide>""" else ""
            if (cover != null) {
                putBytes("OEBPS/$imgName", coverImage)
                putBytes("OEBPS/Images/outra.jpg", jpeg(10, 10))
            }
            put("OEBPS/content.opf",
                """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>$TITLE</dc:title><dc:creator>$AUTHOR</dc:creator><dc:language>pt-BR</dc:language>$meta</metadata>""" +
                    """<manifest><item id="cover" href="Text/cover.xhtml" media-type="application/xhtml+xml"/>$imgItem$items$navItem</manifest><spine${if (epub2) " toc=\"ncx\"" else ""}><itemref idref="cover"/>$spine</spine>$guide</package>""")
            val img = if (cover == "guide") """<img src="../$imgName"/>""" else ""
            put("OEBPS/Text/cover.xhtml", """<html><body>$img<h1>$TITLE</h1><p>$AUTHOR</p></body></html>""")
            CHAPTERS.forEachIndexed { i, (t, ps) ->
                put("OEBPS/Text/c${i + 1}.xhtml", """<html xmlns="http://www.w3.org/1999/xhtml"><head><title>x</title></head><body><h2>$t</h2>${ps.joinToString("") { "<p>$it</p>" }}</body></html>""")
            }
            if (epub2) {
                val points = CHAPTERS.indices.joinToString("") { """<navPoint id="n$it"><navLabel><text>${CHAPTERS[it].first}</text></navLabel><content src="Text/c${it + 1}.xhtml"/></navPoint>""" }
                put("OEBPS/toc.ncx", """<?xml version="1.0"?><ncx xmlns="http://www.daisy.org/z3986/2005/ncx/"><navMap>$points</navMap></ncx>""")
            } else {
                val links = CHAPTERS.indices.joinToString("") { """<li><a href="Text/c${it + 1}.xhtml">${CHAPTERS[it].first}</a></li>""" }
                put("OEBPS/nav.xhtml", """<html xmlns:epub="http://www.idpf.org/2007/ops"><body><nav epub:type="toc"><ol>$links</ol></nav></body></html>""")
            }
        }
        return out.toByteArray()
    }

    /** imagem JPEG de verdade (a capa) */
    fun jpeg(w: Int = 300, h: Int = 450): ByteArray {
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.rgb(200, 60, 40))
        return ByteArrayOutputStream().also { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
    }

    /**
     * PDF com uma página de rosto e uma página por capítulo.
     * bookmarks = marcadores do PDF; scanned = páginas sem texto (como um PDF escaneado).
     */
    fun pdf(bookmarks: Boolean = true, scanned: Boolean = false): ByteArray {
        PDDocument().use { doc ->
            doc.documentInformation.title = TITLE
            doc.documentInformation.author = AUTHOR
            val font = PDType1Font.HELVETICA
            fun page(lines: List<String>): PDPage {
                val p = PDPage()
                doc.addPage(p)
                if (!scanned) {
                    PDPageContentStream(doc, p).use { cs ->
                        cs.beginText(); cs.setFont(font, 11f); cs.setLeading(15f); cs.newLineAtOffset(60f, 720f)
                        lines.forEach { cs.showText(it); cs.newLine() }
                        cs.endText()
                    }
                }
                return p
            }
            page(listOf(TITLE, AUTHOR))
            val starts = CHAPTERS.map { (t, ps) -> page(listOf(t, "") + ps.flatMap { wrap(it) + "" }) }
            if (bookmarks) {
                val outline = PDDocumentOutline()
                doc.documentCatalog.documentOutline = outline
                CHAPTERS.forEachIndexed { i, (t, _) ->
                    outline.addLast(PDOutlineItem().apply { title = t; setDestination(starts[i]) })
                }
            }
            val out = ByteArrayOutputStream()
            doc.save(out)
            return out.toByteArray()
        }
    }

    /** quebra o parágrafo em linhas de até ~90 caracteres (o PDF não quebra sozinho) */
    private fun wrap(p: String): List<String> {
        val lines = mutableListOf(StringBuilder())
        p.split(' ').forEach { w ->
            if (lines.last().length + w.length > 90) lines += StringBuilder()
            if (lines.last().isNotEmpty()) lines.last().append(' ')
            lines.last().append(w)
        }
        return lines.map { it.toString() }
    }
}
