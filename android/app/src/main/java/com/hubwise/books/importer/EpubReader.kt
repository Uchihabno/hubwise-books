package com.hubwise.books.importer

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.parser.Parser
import java.io.ByteArrayInputStream
import java.net.URLDecoder
import java.util.zip.ZipInputStream

/*
 * Leitor de EPUB. Um EPUB é um ZIP com páginas HTML:
 * 1. META-INF/container.xml aponta o arquivo OPF;
 * 2. o OPF traz título, autor, a lista de arquivos (manifest) e a
 *    ordem de leitura (spine);
 * 3. o sumário (nav do EPUB 3 ou NCX do EPUB 2) dá o nome dos capítulos.
 * O texto de cada página HTML é extraído com o jsoup (licença MIT).
 */
object EpubReader {
    /** limite de segurança: arquivos internos maiores que isso são ignorados */
    private const val MAX_ENTRY_BYTES = 30L * 1024 * 1024

    fun read(bytes: ByteArray): ExtractedBook {
        val files = unzip(bytes)
        if (files.isEmpty()) throw ImportException(ImportErrorKind.CORRUPTED)
        if (hasDrm(files)) throw ImportException(ImportErrorKind.PROTECTED)

        val container = files["META-INF/container.xml"] ?: throw ImportException(ImportErrorKind.CORRUPTED)
        val opfPath = xml(container).selectFirst("rootfile")?.attr("full-path")
            ?.takeIf { it.isNotBlank() } ?: throw ImportException(ImportErrorKind.CORRUPTED)
        val opf = xml(files[opfPath] ?: throw ImportException(ImportErrorKind.CORRUPTED))
        val base = opfPath.substringBeforeLast('/', "")

        val title = opf.selectFirst("metadata > dc|title, metadata > title")?.text()?.trim()?.ifBlank { null }
        val author = opf.selectFirst("metadata > dc|creator, metadata > creator")?.text()?.trim()?.ifBlank { null }

        // manifest: id → caminho do arquivo dentro do ZIP
        val manifest = opf.select("manifest > item").associate { it.attr("id") to resolve(base, it.attr("href")) }
        val spine = opf.select("spine > itemref").mapNotNull { manifest[it.attr("idref")] }
        if (spine.isEmpty()) throw ImportException(ImportErrorKind.CORRUPTED)

        val tocTitles = tocTitles(opf, files, base)

        val chapters = spine.mapIndexedNotNull { i, path ->
            val html = files[path] ?: return@mapIndexedNotNull null
            val doc = Jsoup.parse(String(html, Charsets.UTF_8))
            val text = textOf(doc)
            if (Chapters.wordCount(text) < Chapters.MIN_CHAPTER_WORDS) return@mapIndexedNotNull null // capa, créditos, sumário
            val name = tocTitles[path]
                ?: doc.selectFirst("h1, h2, h3")?.text()?.trim()?.ifBlank { null }
                ?: "Capítulo ${i + 1}"
            RawChapter(name, text)
        }
        if (chapters.isEmpty()) throw ImportException(ImportErrorKind.EMPTY)
        return ExtractedBook(title, author, chapters, pages = null)
    }

    private fun xml(bytes: ByteArray): Document = Jsoup.parse(String(bytes, Charsets.UTF_8), "", Parser.xmlParser())

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> = try {
        val out = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                if (!e.isDirectory) {
                    val data = zip.readBytes()
                    if (data.size <= MAX_ENTRY_BYTES) out[e.name] = data
                }
            }
        }
        out
    } catch (e: Exception) {
        throw ImportException(ImportErrorKind.CORRUPTED, e)
    }

    /**
     * DRM: encryption.xml cifrando páginas de texto. (Fontes "ofuscadas"
     * também aparecem ali e são permitidas, então só contam .html/.xhtml.)
     */
    private fun hasDrm(files: Map<String, ByteArray>): Boolean {
        val enc = files["META-INF/encryption.xml"] ?: return false
        return xml(enc).select("CipherReference").any {
            val uri = it.attr("URI").lowercase()
            uri.endsWith(".html") || uri.endsWith(".xhtml") || uri.endsWith(".htm")
        }
    }

    /** "Text/../ch1.xhtml#x" relativo à pasta do OPF → "OEBPS/ch1.xhtml" */
    private fun resolve(base: String, href: String): String {
        val clean = URLDecoder.decode(href.substringBefore('#'), "UTF-8")
        val parts = (if (base.isEmpty()) emptyList() else base.split('/')).toMutableList()
        clean.split('/').forEach { p ->
            when (p) {
                "", "." -> {}
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts += p
            }
        }
        return parts.joinToString("/")
    }

    /** Nomes do sumário por arquivo: EPUB 3 (nav) ou EPUB 2 (toc.ncx). */
    private fun tocTitles(opf: Document, files: Map<String, ByteArray>, base: String): Map<String, String> {
        val titles = linkedMapOf<String, String>()
        val navItem = opf.select("manifest > item").firstOrNull { it.attr("properties").split(' ').contains("nav") }
        if (navItem != null) {
            val navPath = resolve(base, navItem.attr("href"))
            val navBase = navPath.substringBeforeLast('/', "")
            files[navPath]?.let { bytes ->
                val nav = Jsoup.parse(String(bytes, Charsets.UTF_8))
                val toc = nav.select("nav").firstOrNull { it.attr("epub:type") == "toc" } ?: nav.selectFirst("nav")
                toc?.select("a[href]")?.forEach { a ->
                    val path = resolve(navBase, a.attr("href"))
                    val t = a.text().trim()
                    if (t.isNotEmpty()) titles.putIfAbsent(path, t)
                }
            }
        }
        if (titles.isEmpty()) {
            val ncxId = opf.selectFirst("spine")?.attr("toc").orEmpty()
            val ncxItem = opf.select("manifest > item").firstOrNull {
                it.attr("id") == ncxId || it.attr("media-type") == "application/x-dtbncx+xml"
            }
            if (ncxItem != null) {
                val ncxPath = resolve(base, ncxItem.attr("href"))
                val ncxBase = ncxPath.substringBeforeLast('/', "")
                files[ncxPath]?.let { bytes ->
                    xml(bytes).select("navPoint").forEach { np ->
                        val t = np.selectFirst("navLabel > text")?.text()?.trim().orEmpty()
                        val src = np.selectFirst("content")?.attr("src").orEmpty()
                        if (t.isNotEmpty() && src.isNotEmpty()) titles.putIfAbsent(resolve(ncxBase, src), t)
                    }
                }
            }
        }
        return titles
    }

    /** Texto de uma página HTML, um parágrafo por bloco. */
    private fun textOf(doc: Document): String {
        val body = doc.body() ?: return ""
        body.select("script, style, nav").remove()
        val blocks = body.select("p, h1, h2, h3, h4, h5, h6, li, blockquote, pre")
            .filter { b -> b.parents().none { it.tagName() in setOf("p", "li", "blockquote") } } // sem repetir aninhados
            .map { it.text().trim() }
            .filter { it.isNotEmpty() }
        val text = if (blocks.isNotEmpty()) blocks.joinToString("\n\n") else body.text()
        return Chapters.clean(text)
    }
}
