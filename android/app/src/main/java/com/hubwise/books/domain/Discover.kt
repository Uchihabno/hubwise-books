package com.hubwise.books.domain

import kotlin.math.roundToInt

/*
 * "Descubra" (Início): obras brasileiras em domínio público para
 * adicionar com um toque (src/data/discover.ts). Sinopses escritas
 * para o projeto. Entram como "Aguardando narração".
 */
data class DiscoverItem(
    val id: String,
    val title: String,
    val author: String,
    val year: Int,
    val category: Category,
    val pages: Int,
    val cover: CoverArt,
    val blurb: String,
    val chapters: List<Pair<String, Int>>,
)

object Discover {
    private fun m(min: Int) = min * 60

    val all = listOf(
        DiscoverItem(
            "quincas-borba", "Quincas Borba", "Machado de Assis", 1891, Category.LITERATURA, 304, CoverArt(28, CoverMotif.SUN),
            "Rubião herda a fortuna de um filósofo excêntrico, e o cão que leva o nome dele, e parte para o Rio de Janeiro.",
            listOf("Capítulo I" to m(6), "Capítulo II" to m(5), "Capítulo III" to m(7), "Capítulo IV" to m(6), "Capítulo V" to m(8)),
        ),
        DiscoverItem(
            "senhora", "Senhora", "José de Alencar", 1875, Category.LITERATURA, 272, CoverArt(330, CoverMotif.WAVES),
            "Aurélia, agora rica, decide \"comprar\" o marido que um dia a trocou por um dote maior.",
            listOf(
                "Primeira parte · O preço" to m(22), "Segunda parte · Quitação" to m(25),
                "Terceira parte · Posse" to m(24), "Quarta parte · Resgate" to m(21),
            ),
        ),
        DiscoverItem(
            "o-ateneu", "O Ateneu", "Raul Pompeia", 1888, Category.FICCAO, 240, CoverArt(160, CoverMotif.LINES),
            "Sérgio relembra os anos no internato mais prestigiado do Rio, onde descobre a vida longe de casa.",
            listOf("Capítulo I" to m(18), "Capítulo II" to m(20), "Capítulo III" to m(16), "Capítulo IV" to m(19)),
        ),
    )

    /** Só o que ainda não está na biblioteca */
    fun available(books: List<Book>) = all.filter { d -> books.none { it.id == d.id } }
}

fun DiscoverItem.toBook(now: Long, voice: VoiceId = VoiceId.FABER, speed: Float = 1f) = Book(
    id = id,
    title = title,
    author = author,
    category = category,
    format = BookFormat.EPUB,
    fileName = "$id.epub",
    fileSizeKb = (pages * 1.6).roundToInt(),
    pages = pages,
    importedAt = now,
    cover = cover,
    chapters = chapters.mapIndexed { i, (t, s) -> Chapter("$id-c${i + 1}", t, s) },
    status = BookStatus.NEEDS_NARRATION,
    voice = voice,
    speed = speed,
    favorite = false,
    position = Position(0, 0),
    lastPlayedAt = null,
    completed = false,
)
