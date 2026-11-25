package com.hubwise.books.data

import com.hubwise.books.domain.Book
import com.hubwise.books.domain.BookFormat
import com.hubwise.books.domain.BookStatus
import com.hubwise.books.domain.Category
import com.hubwise.books.domain.Chapter
import com.hubwise.books.domain.CoverArt
import com.hubwise.books.domain.CoverMotif
import com.hubwise.books.domain.Position
import com.hubwise.books.domain.VoiceId
import java.time.OffsetDateTime

/*
 * Livros de exemplo criados na primeira abertura — os mesmos do
 * protótipo (src/data/demoBooks.ts), todas obras em domínio público.
 * Durações e progresso são fictícios, coerentes com o tamanho.
 */
object DemoBooks {
    private fun min(m: Int, s: Int = 0) = m * 60 + s
    private fun at(iso: String) = OffsetDateTime.parse(iso).toInstant().toEpochMilli()
    private fun chapters(bookId: String, vararg list: Pair<String, Int>) =
        list.mapIndexed { i, (title, sec) -> Chapter("$bookId-c${i + 1}", title, sec) }

    val all: List<Book> = listOf(
        Book(
            id = "dom-casmurro",
            title = "Dom Casmurro",
            author = "Machado de Assis",
            category = Category.LITERATURA,
            format = BookFormat.EPUB,
            fileName = "dom-casmurro.epub",
            fileSizeKb = 412,
            pages = 256,
            importedAt = at("2026-11-10T19:24:00-03:00"),
            cover = CoverArt(238, CoverMotif.ARCS),
            chapters = chapters(
                "dom-casmurro",
                "I · Do título" to min(4, 10),
                "II · Do livro" to min(7, 35),
                "III · A denúncia" to min(9, 20),
                "IV · Um dever amaríssimo" to min(5, 45),
                "V · O agregado" to min(8, 15),
                "VI · Tio Cosme" to min(6, 50),
                "VII · D. Glória" to min(9, 5),
                "VIII · É tempo!" to min(3, 40),
                "IX · A ópera" to min(11, 30),
                "X · Aceito a teoria" to min(6, 25),
            ),
            status = BookStatus.READY,
            voice = VoiceId.FABER,
            speed = 1.25f,
            favorite = true,
            position = Position(3, min(2, 30)),
            lastPlayedAt = at("2026-11-22T22:10:00-03:00"),
            completed = false,
        ),
        Book(
            id = "o-alienista",
            title = "O Alienista",
            author = "Machado de Assis",
            category = Category.FICCAO,
            format = BookFormat.PDF,
            fileName = "o-alienista.pdf",
            fileSizeKb = 1840,
            pages = 96,
            importedAt = at("2026-11-18T08:02:00-03:00"),
            cover = CoverArt(168, CoverMotif.LINES),
            chapters = chapters(
                "o-alienista",
                "I · De como Itaguaí ganhou uma casa de orates" to min(8, 40),
                "II · Torrentes de loucos" to min(7, 10),
                "III · Deus sabe o que faz!" to min(6, 55),
                "IV · Uma teoria nova" to min(9, 30),
                "V · O terror" to min(11, 5),
                "VI · A rebelião" to min(8, 20),
                "VII · O inesperado" to min(7, 45),
                "VIII · As angústias do boticário" to min(6, 15),
                "IX · Dois lindos casos" to min(5, 50),
                "X · A restauração" to min(9, 10),
                "XI · O assombro de Itaguaí" to min(4, 35),
                "XII · O final do § 4º" to min(6, 0),
                "XIII · Plus ultra!" to min(5, 25),
            ),
            status = BookStatus.READY,
            voice = VoiceId.FABER,
            speed = 1f,
            favorite = false,
            position = Position(1, min(3, 0)),
            lastPlayedAt = at("2026-11-19T12:40:00-03:00"),
            completed = false,
        ),
        Book(
            id = "a-metamorfose",
            title = "A Metamorfose",
            author = "Franz Kafka",
            category = Category.FICCAO,
            format = BookFormat.TXT,
            fileName = "a-metamorfose.txt",
            fileSizeKb = 138,
            pages = 104,
            importedAt = at("2026-10-28T21:15:00-03:00"),
            cover = CoverArt(24, CoverMotif.SUN),
            chapters = chapters(
                "a-metamorfose",
                "Parte I" to min(48, 20),
                "Parte II" to min(52, 10),
                "Parte III" to min(44, 35),
            ),
            status = BookStatus.READY,
            voice = VoiceId.FABER,
            speed = 1.5f,
            favorite = true,
            position = Position(2, min(44, 35)),
            lastPlayedAt = at("2026-11-05T23:02:00-03:00"),
            completed = true,
        ),
        Book(
            id = "memorias-postumas",
            title = "Memórias Póstumas de Brás Cubas",
            author = "Machado de Assis",
            category = Category.LITERATURA,
            format = BookFormat.EPUB,
            fileName = "memorias-postumas.epub",
            fileSizeKb = 506,
            pages = 288,
            importedAt = at("2026-11-22T17:48:00-03:00"),
            cover = CoverArt(292, CoverMotif.WAVES),
            chapters = chapters(
                "memorias-postumas",
                "I · Óbito do autor" to min(6, 40),
                "II · O emplasto" to min(4, 55),
                "III · Genealogia" to min(5, 30),
                "IV · A ideia fixa" to min(6, 10),
                "V · Em que aparece a orelha de uma senhora" to min(4, 20),
                "VI · Chimène, qui l’eût dit?" to min(7, 5),
                "VII · O delírio" to min(12, 40),
                "VIII · Razão contra sandice" to min(3, 50),
            ),
            status = BookStatus.NEEDS_NARRATION,
            voice = VoiceId.FABER,
            speed = 1f,
            favorite = false,
            position = Position(0, 0),
            lastPlayedAt = null,
            completed = false,
        ),
    )
}
