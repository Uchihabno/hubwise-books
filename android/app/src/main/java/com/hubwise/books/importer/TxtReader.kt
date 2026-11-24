package com.hubwise.books.importer

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/*
 * Leitor de TXT. Tenta UTF-8 (o padrão atual); se o arquivo não for
 * UTF-8 válido, lê como Windows-1252 (arquivos antigos do Windows),
 * para os acentos não virarem "Ã©".
 */
object TxtReader {
    fun decode(bytes: ByteArray): String = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (e: CharacterCodingException) {
        String(bytes, Charset.forName("windows-1252"))
    }

    fun read(bytes: ByteArray): ExtractedBook {
        val text = Chapters.clean(decode(bytes))
        if (Chapters.wordCount(text) == 0) throw ImportException(ImportErrorKind.EMPTY)
        return ExtractedBook(title = null, author = null, chapters = Chapters.split(text), pages = null)
    }
}
