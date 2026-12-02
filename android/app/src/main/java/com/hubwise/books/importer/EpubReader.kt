package com.hubwise.books.importer

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.parser.Parser
import org.jsoup.select.NodeTraversor
import org.jsoup.select.NodeVisitor
import java.io.File
import java.util.zip.ZipFile

/*
 * Leitor de EPUB. Um EPUB é um ZIP com páginas HTML:
 * 1. META-INF/container.xml aponta o arquivo OPF;
 * 2. o OPF traz título, autor, a lista de arquivos (manifest) e a
 *    ordem de leitura (spine);
 * 3. o sumário (nav do EPUB 3 ou NCX do EPUB 2) dá o nome dos capítulos.
 * O texto de cada página HTML é extraído com o jsoup (licença MIT).
 *
 * Segurança e memória (revisão do A3):
 * - só lemos os arquivos de texto do ZIP (opf, ncx, html, xml), nunca imagens e fontes;
 * - cada arquivo é lido com limite, e há um limite para a soma (evita "zip bomb");
 * - nada é gravado no disco (sem risco de "zip slip").
 */
object EpubReader {
    private const val MAX_ENTRY_BYTES = 20L * 1024 * 1024
    private const val MAX_TOTAL_BYTES = 100L * 1024 * 1024
    private val TEXT_EXTENSIONS = setOf("opf", "ncx", "xhtml", "html", "htm", "xml")
    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "gif", "webp")
    private const val MAX_COVER_BYTES = 10L * 1024 * 1024
    private val HTML_TYPES = setOf("application/xhtml+xml", "text/html")

    /** Blocos que começam um parágrafo novo ao extrair o texto. */
    private val BLOCKS = setOf(
        "p", "div", "section", "article", "header", "footer", "aside", "main", "blockquote", "pre", "li", "ul", "ol",
        "h1", "h2", "h3", "h4", "h5", "h6", "table", "tr", "dd", "dt", "figure", "figcaption", "hr",
    )

    /** Para os testes: lê a partir de bytes (o app usa o arquivo). */
    fun read(bytes: ByteArray): ExtractedBook {
        val tmp = File.createTempFile("epub", ".epub")
        return try {
            tmp.writeBytes(bytes)
            read(tmp)
        } finally {
            tmp.delete()
        }
    }

    fun read(file: File): ExtractedBook {
        val files = unzip(file)
        if (files.isEmpty()) throw ImportException(ImportErrorKind.CORRUPTED)
        if (hasDrm(files)) throw ImportException(ImportErrorKind.PROTECTED)

        val container = files["META-INF/container.xml"] ?: throw ImportException(ImportErrorKind.CORRUPTED)
        val opfPath = xml(container).selectFirst("rootfile")?.attr("full-path")
            ?.takeIf { it.isNotBlank() } ?: throw ImportException(ImportErrorKind.CORRUPTED)
        val opf = xml(files[opfPath] ?: throw ImportException(ImportErrorKind.CORRUPTED))
        val base = opfPath.substringBeforeLast('/', "")

        val title = opf.selectFirst("metadata > dc|title, metadata > title")?.text()?.trim()?.ifBlank { null }
        val author = opf.selectFirst("metadata > dc|creator, metadata > creator")?.text()?.trim()?.ifBlank { null }

        // manifest: id → (caminho dentro do ZIP, tipo)
        val manifest = opf.select("manifest > item").associate {
            it.attr("id") to (resolve(base, it.attr("href")) to it.attr("media-type").lowercase())
        }
        // ordem de leitura, só com páginas HTML (imagem na spine não vira "capítulo")
        val spine = opf.select("spine > itemref").mapNotNull { manifest[it.attr("idref")] }
            .filter { (path, type) -> type in HTML_TYPES || path.substringAfterLast('.').lowercase() in setOf("xhtml", "html", "htm") }
            .map { it.first }
        if (spine.isEmpty()) throw ImportException(ImportErrorKind.CORRUPTED)

        val toc = tocEntries(opf, files, base)

        val tocFiles = toc.map { it.file }.toSet()
        val pieces = spine.flatMapIndexed { fi, path ->
            val html = files[path] ?: return@flatMapIndexed emptyList()
            val doc = Jsoup.parse(String(html, Charsets.UTF_8))
            val inToc = path in tocFiles
            chaptersOf(doc, toc.filter { it.file == path }).map { Piece(fi, it, inToc && it.title != "Início") }
        }
        val firstToc = spine.indexOfFirst { it in tocFiles }
        // sumário que cobre pouco do livro (só as partes, por exemplo): fica a divisão por arquivo
        val after = pieces.filter { it.file >= firstToc }
        val loose = after.count { !it.inToc && Chapters.wordCount(it.chapter.text) >= Chapters.MIN_CHAPTER_WORDS }
        val useToc = firstToc >= 0 && loose <= after.count { it.inToc }
        val raw = if (useToc) structured(pieces, firstToc) else pieces.map { it.chapter }
        // capa, créditos e páginas de parte (quase sem texto) saem; a numeração é feita depois disso
        var n = 0
        val chapters = raw.filter { Chapters.wordCount(it.text) >= Chapters.MIN_CHAPTER_WORDS }
            .map { ch ->
                when {
                    ch.front -> if (ch.title.isEmpty()) ch.copy(title = "Abertura") else ch
                    else -> { n++; if (ch.title.isEmpty()) ch.copy(title = "Capítulo $n") else ch }
                }
            }
        if (chapters.isEmpty()) throw ImportException(ImportErrorKind.EMPTY)
        return ExtractedBook(title, author, chapters, pages = null, cover = coverOf(file, opf, manifest, files, base))
    }

    /**
     * UX 2.0 · a imagem da capa, do jeito que os EPUBs a declaram (na ordem):
     * item com properties="cover-image" (EPUB 3); <meta name="cover"> (EPUB 2);
     * a imagem dentro da página de capa (<guide type="cover">); imagem com "cover" no nome.
     * Nada encontrado (ou grande demais): null, e o livro fica com a capa gerada.
     */
    /** UX 2.0: só a capa (reimportar um livro que já existe), sem extrair os capítulos */
    fun coverOnly(file: File): ByteArray? = runCatching {
        val files = unzip(file)
        val container = files["META-INF/container.xml"] ?: return null
        val opfPath = xml(container).selectFirst("rootfile")?.attr("full-path")?.takeIf { it.isNotBlank() } ?: return null
        val opf = xml(files[opfPath] ?: return null)
        val base = opfPath.substringBeforeLast('/', "")
        val manifest = opf.select("manifest > item").associate {
            it.attr("id") to (resolve(base, it.attr("href")) to it.attr("media-type").lowercase())
        }
        coverOf(file, opf, manifest, files, base)
    }.getOrNull()

    private fun coverOf(file: File, opf: Document, manifest: Map<String, Pair<String, String>>, files: Map<String, ByteArray>, base: String): ByteArray? = runCatching {
        val images = manifest.filterValues { (path, type) -> type.startsWith("image/") || path.substringAfterLast('.').lowercase() in IMAGE_EXTENSIONS }
        val byProperty = opf.select("manifest > item").firstOrNull { it.attr("properties").split(' ').contains("cover-image") }
            ?.let { manifest[it.attr("id")]?.first }
        val byMeta = opf.select("metadata > meta[name=cover]").firstOrNull()?.attr("content")
            ?.let { id -> images[id]?.first ?: images.values.firstOrNull { it.first.endsWith(id) }?.first }
        val byGuide = opf.select("guide > reference[type=cover]").firstOrNull()?.attr("href")?.let { href ->
            val page = resolve(base, href.substringBefore('#'))
            val html = files[page] ?: return@let null
            val img = Jsoup.parse(String(html, Charsets.UTF_8)).selectFirst("img[src], image")
            val src = img?.attr("src")?.ifBlank { null } ?: img?.attr("xlink:href")?.ifBlank { null } ?: img?.attr("href")
            src?.let { resolve(page.substringBeforeLast('/', ""), it) }
        }
        val byName = images.values.firstOrNull { (path, _) -> path.substringAfterLast('/').lowercase().contains("cover") }?.first
        val path = byProperty ?: byMeta ?: byGuide ?: byName ?: return null
        ZipFile(file).use { zip ->
            val e = zip.getEntry(path) ?: return null
            if (e.size > MAX_COVER_BYTES) return null
            // o tamanho declarado pode mentir: lê em pedaços e desiste passando do limite
            zip.getInputStream(e).use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > MAX_COVER_BYTES) return null
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
        }
    }.getOrNull()

    private fun xml(bytes: ByteArray): Document = Jsoup.parse(String(bytes, Charsets.UTF_8), "", Parser.xmlParser())

    /** Lê só os arquivos de texto do EPUB, com limite por arquivo e no total. */
    private fun unzip(file: File): Map<String, ByteArray> = try {
        val out = mutableMapOf<String, ByteArray>()
        var total = 0L
        ZipFile(file).use { zip ->
            for (e in zip.entries()) {
                if (e.isDirectory || e.name.substringAfterLast('.').lowercase() !in TEXT_EXTENSIONS) continue
                val data = zip.getInputStream(e).use { input ->
                    val buf = java.io.ByteArrayOutputStream()
                    val chunk = ByteArray(64 * 1024)
                    var size = 0L
                    while (true) {
                        val r = input.read(chunk)
                        if (r < 0) break
                        size += r
                        if (size > MAX_ENTRY_BYTES) return@use null // grande demais: ignora este arquivo
                        buf.write(chunk, 0, r)
                    }
                    buf.toByteArray()
                } ?: continue
                total += data.size
                if (total > MAX_TOTAL_BYTES) throw ImportException(ImportErrorKind.TOO_LARGE)
                out[e.name] = data
            }
        }
        out
    } catch (e: ImportException) {
        throw e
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

    /** Decodifica só "%XX" ("+" continua sendo "+"); se estiver malformado, usa como está. */
    private fun percentDecode(s: String): String = try {
        val bytes = java.io.ByteArrayOutputStream()
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '%' && i + 2 <= s.lastIndex) {
                bytes.write(s.substring(i + 1, i + 3).toInt(16))
                i += 3
            } else {
                bytes.write(ch.toString().toByteArray(Charsets.UTF_8))
                i++
            }
        }
        String(bytes.toByteArray(), Charsets.UTF_8)
    } catch (e: NumberFormatException) {
        s
    }

    /** "Text/../ch1.xhtml" relativo à pasta do OPF → "OEBPS/ch1.xhtml" (sem âncora) */
    private fun resolve(base: String, href: String): String {
        val clean = percentDecode(href.substringBefore('#'))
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

    /** Uma entrada do sumário: arquivo, âncora (id dentro do arquivo, se houver) e título. */
    private const val FRONT_MAX_WORDS = 400

    private class Piece(val file: Int, val chapter: RawChapter, val inToc: Boolean)

    /** começo do livro listado no sumário (só vale antes do primeiro capítulo de verdade); o título inteiro tem que ser isso */
    private val FRONT_TITLES = Regex(
        "^(capa|cover|folha de rosto|p[áa]gina de rosto|rosto|cr[ée]ditos|copyright|direitos autorais|ficha( t[ée]cnica| catalogr[áa]fica)?|" +
            "sum[áa]rio|[íi]ndice|contents|table of contents|title page|ep[íi]grafe|dedicat[óo]ria|mapas?|personagens|" +
            "[áa]rvore geneal[óo]gica|outros livros d[aoe].*|do mesmo autor|tamb[ée]m de .*)[.:]?$",
        RegexOption.IGNORE_CASE,
    )

    /** capítulos que nunca pertencem a uma parte ("Prólogo", "Epílogo"…): encerram a parte anterior */
    private val STANDALONE = Regex(
        "^(pr[óo]logo|ep[íi]logo|post[- ]?scriptum|posf[áa]cio|pref[áa]cio|introdu[çc][ãa]o|agradecimentos|ap[êe]ndices?|" +
            "gloss[áa]rio|notas?( do autor| da autora| da tradu[çc][ãa]o)?|sobre (o|a) aut(or|ora)|interl[úu]dio|bibliografia|refer[êe]ncias)\\b",
        RegexOption.IGNORE_CASE,
    )

    /** título de parte: "PRIMEIRA PARTE", "Parte II", "Livro um", "Part 1" */
    private val PART_TITLE = Regex(
        "^((primeira|segunda|terceira|quarta|quinta|sexta|s[ée]tima|oitava|nona|d[ée]cima|[úu]ltima)\\s+parte|" +
            "(parte|livro|part|book|volume)\\s+([ivxlc]+|\\d{1,3}|um|uma|dois|duas|tr[êe]s|quatro|cinco|seis|sete|oito|nove|dez|one|two|three|four|five|six))\\b",
        RegexOption.IGNORE_CASE,
    )

    /** "1", "Capítulo 3", "IV", "Capítulo XII" */
    private val NUMBERED = Regex("(?i)((cap[íi]tulo|chapter)\\s+)?(\\d{1,4}|[ivxlc]{1,7})[.:]?")

    /**
     * MEL-03 · capítulos como no sumário do livro:
     * - o que vem antes da 1ª página do sumário e é curto (capa, créditos, dedicatória) fica marcado como "começo do livro";
     * - página que não está no sumário, depois dele, é continuação do capítulo anterior (não vira capítulo novo);
     *   logo depois de uma página de parte, começa a parte (vira o 1º capítulo dela);
     * - página de parte ("PRIMEIRA PARTE", ou título curto em caixa alta sem texto) define a parte dos seguintes;
     *   com texto (epígrafe longa), o texto fica como um trecho no começo da parte;
     * - "Prólogo", "Epílogo" etc. não pertencem a parte nenhuma.
     */
    private fun structured(pieces: List<Piece>, firstToc: Int): List<RawChapter> {
        val out = ArrayList<RawChapter>()
        var part: String? = null
        var afterPartPage = false
        var mainStarted = false
        for (p in pieces) {
            val ch = p.chapter
            if (p.file < firstToc) {
                // texto curto antes do sumário (créditos, dedicatória, epígrafe) é começo do livro;
                // um texto longo ali (introdução fora do sumário) continua sendo capítulo
                val short = Chapters.wordCount(ch.text) < FRONT_MAX_WORDS
                out += if (short) ch.copy(front = true) else ch
                if (!short) mainStarted = true
                continue
            }
            if (!p.inToc) {
                val last = out.lastOrNull()
                if (!afterPartPage && last != null && !last.front) {
                    out[out.lastIndex] = last.copy(text = last.text + "\n\n" + ch.text)
                } else {
                    out += ch.copy(part = part, front = !mainStarted && Chapters.wordCount(ch.text) < FRONT_MAX_WORDS && part == null)
                    if (!out.last().front) mainStarted = true
                    afterPartPage = false
                }
                continue
            }
            val title = ch.title.trim()
            if (!mainStarted && FRONT_TITLES.matches(title)) {
                out += ch.copy(front = true)
                continue
            }
            val words = Chapters.wordCount(ch.text)
            val standalone = STANDALONE.containsMatchIn(title)
            val numbered = NUMBERED.matches(title)
            val caps = title.length in 3..60 && title.any { it.isLetter() } && title.none { it.isLowerCase() }
            val isPart = !standalone && !numbered && title.isNotEmpty() &&
                (PART_TITLE.containsMatchIn(title) || (caps && words < Chapters.MIN_CHAPTER_WORDS))
            if (isPart) {
                part = title
                afterPartPage = true
                // página de parte com texto (epígrafe, introdução da parte): fica como trecho da parte
                if (words >= Chapters.MIN_CHAPTER_WORDS) {
                    out += ch.copy(part = title)
                    mainStarted = true
                    afterPartPage = false
                }
                continue
            }
            if (standalone) part = null
            out += ch.copy(part = part)
            mainStarted = true
            afterPartPage = false
        }
        return out
    }

    private data class TocEntry(val file: String, val anchor: String?, val title: String)

    private fun entry(base: String, href: String, title: String) =
        TocEntry(resolve(base, href), href.substringAfter('#', "").ifBlank { null }?.let(::percentDecode), title)

    /** Sumário: EPUB 3 (nav) ou EPUB 2 (toc.ncx), na ordem em que aparece. */
    private fun tocEntries(opf: Document, files: Map<String, ByteArray>, base: String): List<TocEntry> {
        val out = mutableListOf<TocEntry>()
        val navItem = opf.select("manifest > item").firstOrNull { it.attr("properties").split(' ').contains("nav") }
        if (navItem != null) {
            val navPath = resolve(base, navItem.attr("href"))
            val navBase = navPath.substringBeforeLast('/', "")
            files[navPath]?.let { bytes ->
                val nav = Jsoup.parse(String(bytes, Charsets.UTF_8))
                val toc = nav.select("nav").firstOrNull { it.attr("epub:type") == "toc" } ?: nav.selectFirst("nav")
                toc?.select("a[href]")?.forEach { a ->
                    val t = a.text().trim()
                    if (t.isNotEmpty()) out += entry(navBase, a.attr("href"), t)
                }
            }
        }
        if (out.isEmpty()) {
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
                        if (t.isNotEmpty() && src.isNotEmpty()) out += entry(ncxBase, src, t)
                    }
                }
            }
        }
        return out
    }

    private const val MARK = "\u0000CAP"

    /**
     * Capítulos de uma página HTML. Se o sumário aponta 2 ou mais âncoras
     * dentro desta página (EPUBs do Projeto Gutenberg, por exemplo), a
     * página é dividida nesses pontos; senão, é um capítulo só.
     */
    private fun chaptersOf(doc: Document, entries: List<TocEntry>): List<RawChapter> {
        val body = doc.body() ?: return emptyList()
        body.select("script, style, nav").remove()
        val anchored = entries.filter { it.anchor != null && body.getElementById(it.anchor!!) != null }
        if (anchored.size >= 2) {
            // marca o começo de cada capítulo no próprio HTML e corta o texto nas marcas
            anchored.forEachIndexed { i, e -> body.getElementById(e.anchor!!)?.before(TextNode("$MARK$i\u0000")) }
            val text = textOf(body)
            val pieces = text.split(Regex("\u0000CAP(\\d+)\u0000"))
            val ids = Regex("\u0000CAP(\\d+)\u0000").findAll(text).map { it.groupValues[1].toInt() }.toList()
            val result = mutableListOf<RawChapter>()
            pieces.forEachIndexed { k, piece ->
                val body2 = Chapters.clean(piece)
                if (k == 0) {
                    // texto antes da 1ª âncora: só entra se for longo (prefácio)
                    if (Chapters.wordCount(body2) >= 200) result += RawChapter("Início", body2)
                } else {
                    result += RawChapter(anchored[ids[k - 1]].title, body2)
                }
            }
            return result
        }
        val text = textOf(body)
        val name = entries.firstOrNull()?.title
            ?: doc.selectFirst("h1, h2, h3")?.text()?.trim()?.ifBlank { null }
            ?: "" // numerado depois de filtrar
        return listOf(RawChapter(name, text))
    }

    /**
     * Texto de uma página: percorre TODOS os nós de texto (inclusive dentro
     * de div/section) e começa um parágrafo novo a cada bloco.
     */
    private fun textOf(root: Element): String {
        val sb = StringBuilder()
        NodeTraversor.traverse(object : NodeVisitor {
            override fun head(node: Node, depth: Int) {
                when (node) {
                    is TextNode -> sb.append(node.text())
                    is Element -> when {
                        node.normalName() == "br" -> sb.append('\n')
                        node.normalName() in BLOCKS -> sb.append("\n\n")
                    }
                }
            }

            override fun tail(node: Node, depth: Int) {
                if (node is Element && node.normalName() in BLOCKS) sb.append("\n\n")
            }
        }, root)
        return Chapters.clean(sb.toString().lines().joinToString("\n") { it.replace(Regex("[ \\t]+"), " ").trim() })
    }
}
