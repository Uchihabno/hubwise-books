package com.hubwise.books.importer

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/*
 * Leitor de TXT. Descobre a codificação, nesta ordem:
 * 1. marca no início do arquivo (BOM): UTF-8, UTF-16 LE ou BE
 *    (o "Unicode" do Bloco de Notas do Windows é UTF-16 LE);
 * 2. muitos bytes zero → UTF-16 sem marca;
 * 3. UTF-8 válido;
 * 4. senão, Windows-1252 (arquivos antigos "ANSI"), para os acentos não virarem "Ã©".
 */
object TxtReader {
    /** TXT é lido inteiro na memória: acima disso, "Arquivo grande demais" */
    const val MAX_BYTES = 30L * 1024 * 1024

    fun decode(bytes: ByteArray): String {
        fun b(i: Int) = bytes.getOrNull(i)?.toInt()?.and(0xFF)
        return when {
            b(0) == 0xEF && b(1) == 0xBB && b(2) == 0xBF -> String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
            b(0) == 0xFF && b(1) == 0xFE -> String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            b(0) == 0xFE && b(1) == 0xFF -> String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            looksUtf16(bytes, oddZeros = true) -> String(bytes, Charsets.UTF_16LE)
            looksUtf16(bytes, oddZeros = false) -> String(bytes, Charsets.UTF_16BE)
            else -> try {
                Charsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString()
            } catch (e: CharacterCodingException) {
                String(bytes, Charset.forName("windows-1252"))
            }
        }
    }

    /** Texto em UTF-16 sem marca: metade dos bytes (as posições ímpares no LE) são zero. */
    private fun looksUtf16(bytes: ByteArray, oddZeros: Boolean): Boolean {
        val n = minOf(bytes.size, 4000) / 2 * 2
        if (n < 8) return false
        var zeros = 0
        for (i in (if (oddZeros) 1 else 0) until n step 2) if (bytes[i].toInt() == 0) zeros++
        return zeros > n / 2 * 0.6
    }

    fun read(bytes: ByteArray): ExtractedBook {
        val text = Chapters.clean(decode(bytes))
        if (Chapters.wordCount(text) == 0) throw ImportException(ImportErrorKind.EMPTY)
        return ExtractedBook(title = null, author = null, chapters = Chapters.split(text), pages = null)
    }
}
