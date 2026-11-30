package com.hubwise.books.importer

import kotlin.math.ceil
import kotlin.math.max

/*
 * Separar um texto corrido em capítulos e estimar a duração.
 * Kotlin puro (sem Android): testado em ChaptersTest.
 */
object Chapters {
    /** Velocidade média de narração em 1x (palavras por minuto). */
    const val WORDS_PER_MINUTE = 150

    /** Palavras por página, para estimar páginas de TXT e EPUB. */
    const val WORDS_PER_PAGE = 250

    /** Capítulos com menos palavras que isto são sumário, título etc. e são descartados. */
    const val MIN_CHAPTER_WORDS = 30

    /** Tamanho das partes quando o texto não tem títulos de capítulo. */
    const val PART_WORDS = 3000

    /**
     * Número de capítulo: algarismos, romano EM MAIÚSCULAS ou ordinal por extenso.
     * Romano minúsculo não vale: "Livro vi o que..." e "parte civil" são frases, não títulos.
     */
    private const val NUMBER = "(?:\\d{1,3}|[IVXLCDM]{1,7}|(?iu:primeir[oa]|segund[oa]|terceir[oa]|quart[oa]|quint[oa]|únic[oa]))"

    /**
     * "Capítulo I", "CAPÍTULO 2 – A chegada", "Parte III", "Livro primeiro", "Chapter 4".
     * Depois do número: fim da linha, pontuação/traço, ou espaço + maiúscula (subtítulo).
     */
    private val HEADING = Regex(
        "^(?iu:cap[ií]tulo|cap\\.|parte|livro|chapter|part)\\s+$NUMBER(?:$|\\s*[.:)–—-]|\\s+[\\p{Lu}\"“(]).{0,70}$",
    )

    /** linha só com número romano: "I", "XII." (comum em Machado de Assis) */
    private val ROMAN_ONLY = Regex("^[IVXLC]{1,7}\\.?$")

    /** A linha parece título de capítulo ("Capítulo 3", "PARTE II")? */
    fun isHeading(line: String): Boolean = HEADING.matches(line.trim())

    fun wordCount(text: String): Int = text.split(Regex("\\s+")).count { it.isNotBlank() }

    /** Duração estimada da narração em 1x, em segundos (mínimo 1 s se houver texto). */
    fun estimateSec(text: String): Int {
        val w = wordCount(text)
        return if (w == 0) 0 else max(1, ceil(w * 60.0 / WORDS_PER_MINUTE).toInt())
    }

    fun estimatePages(totalWords: Int): Int = max(1, ceil(totalWords.toDouble() / WORDS_PER_PAGE).toInt())

    /** Normaliza quebras de linha e espaços, mantendo parágrafos (linha em branco). */
    fun clean(text: String): String =
        text.replace("\uFEFF", "")
            .replace("\r\n", "\n").replace('\r', '\n')
            .replace("\u00A0", " ")
            .lines().joinToString("\n") { it.trimEnd() }
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()

    /**
     * Texto de PDF: cada linha visual vira uma quebra. Junta as linhas de um
     * mesmo parágrafo e desfaz hifenização ("pala-\nvra" → "palavra").
     */
    fun joinPdfLines(text: String): String =
        clean(text)
            .replace(Regex("(\\p{L})-\\n(\\p{Ll})"), "$1$2")
            // BUG-02: linha curta sem pontuação no começo da página ("22") é título: vira parágrafo próprio
            .replace(Regex("\\A([^\\n.!?…:;]{1,40})\\n(?=[\\p{Lu}—–\"“«])"), "$1\n\n")
            .replace(Regex("(?<=\\n\\n)([^\\n.!?…:;]{1,40})\\n(?=[\\p{Lu}—–\"“«])"), "$1\n\n")
            // fim de frase no fim da linha + fala (travessão/aspas) na seguinte: novo parágrafo
            .replace(Regex("([.!?…\"”»])\\n(?=[—–\"“«])"), "$1\n\n")
            .replace(Regex("(?<!\\n)\\n(?!\\n)"), " ")
            .replace(Regex(" {2,}"), " ")

    /**
     * Separa o texto em capítulos:
     * 1) por títulos ("Capítulo I", "Parte 2"...), se houver 2 ou mais;
     * 2) por linhas só com número romano, se houver 3 ou mais;
     * 3) senão, em partes de ~3.000 palavras.
     * Trechos muito curtos (sumário, folha de rosto) são descartados.
     */
    fun split(fullText: String, fallbackTitle: String = "Parte"): List<RawChapter> {
        val text = clean(fullText)
        if (wordCount(text) == 0) return emptyList()
        val lines = text.lines()
        val byHeading = lines.indices.filter { HEADING.matches(lines[it].trim()) }
        val byRoman = lines.indices.filter { ROMAN_ONLY.matches(lines[it].trim()) && isolated(lines, it) }
        val starts = when {
            byHeading.size >= 2 -> byHeading
            byRoman.size >= 3 -> byRoman
            else -> emptyList()
        }
        val chapters = if (starts.isEmpty()) {
            splitBySize(text, fallbackTitle)
        } else {
            buildList {
                // texto antes do 1º título (prefácio) entra só se for longo
                val before = lines.subList(0, starts.first()).joinToString("\n").trim()
                if (wordCount(before) >= 200) add(RawChapter("Início", before))
                starts.forEachIndexed { i, start ->
                    val end = starts.getOrNull(i + 1) ?: lines.size
                    val title = lines[start].trim().trimEnd('.')
                    val body = lines.subList(start + 1, end).joinToString("\n").trim()
                    add(RawChapter(title, body))
                }
            }
        }
        // títulos iguais em sequência (cabeçalho repetido em cada página) viram um capítulo só
        val merged = mutableListOf<RawChapter>()
        for (ch in chapters) {
            val last = merged.lastOrNull()
            if (last != null && normalizeTitle(last.title) == normalizeTitle(ch.title)) {
                merged[merged.lastIndex] = last.copy(text = (last.text + "\n\n" + ch.text).trim())
            } else {
                merged += ch
            }
        }
        val kept = merged.filter { wordCount(it.text) >= MIN_CHAPTER_WORDS }
        // tudo curto (ex.: um conto pequeno com títulos): fica um capítulo só
        return kept.ifEmpty { listOf(RawChapter("Texto completo", text)) }
    }

    private fun normalizeTitle(t: String) = t.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    /** linha com número romano precisa estar "sozinha" (linha em branco antes ou depois) */
    private fun isolated(lines: List<String>, i: Int): Boolean =
        (i == 0 || lines[i - 1].isBlank()) || (i == lines.lastIndex || lines[i + 1].isBlank())

    /**
     * Pedaços para montar as partes: parágrafos; um parágrafo grande demais
     * (TXT com uma linha por parágrafo, sem linhas em branco) é quebrado por
     * linha, depois por frase, e por fim a cada PART_WORDS palavras.
     */
    private fun units(text: String): List<String> =
        text.split(Regex("\n\\s*\n")).flatMap { p ->
            if (wordCount(p) <= PART_WORDS) {
                listOf(p)
            } else {
                p.split('\n').flatMap { line ->
                    if (wordCount(line) <= PART_WORDS) {
                        listOf(line)
                    } else {
                        line.split(Regex("(?<=[.!?…])\\s+")).flatMap { s ->
                            if (wordCount(s) <= PART_WORDS) listOf(s) else s.split(Regex("\\s+")).chunked(PART_WORDS).map { it.joinToString(" ") }
                        }
                    }
                }
            }
        }

    private fun splitBySize(text: String, title: String): List<RawChapter> {
        val paragraphs = units(text)
        val parts = mutableListOf<StringBuilder>(StringBuilder())
        var words = 0
        for (p in paragraphs) {
            val w = wordCount(p)
            if (words > 0 && words + w > PART_WORDS) {
                parts += StringBuilder()
                words = 0
            }
            if (parts.last().isNotEmpty()) parts.last().append("\n\n")
            parts.last().append(p.trim())
            words += w
        }
        return if (parts.size == 1) {
            listOf(RawChapter("Texto completo", parts[0].toString()))
        } else {
            parts.mapIndexed { i, sb -> RawChapter("$title ${i + 1}", sb.toString()) }
        }
    }
}
