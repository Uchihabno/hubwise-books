package com.hubwise.books.loja

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hubwise.books.HubWiseBooksApp
import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.data.local.AppDatabase
import com.hubwise.books.domain.Book
import com.hubwise.books.domain.BookFormat
import com.hubwise.books.domain.BookStatus
import com.hubwise.books.domain.Category
import com.hubwise.books.domain.Chapter
import com.hubwise.books.domain.CoverArt
import com.hubwise.books.domain.CoverMotif
import com.hubwise.books.domain.Position
import com.hubwise.books.domain.Shelf
import com.hubwise.books.domain.VoiceId
import com.hubwise.books.importer.RawChapter
import com.hubwise.books.importer.TextStore
import com.hubwise.books.narration.Narrator
import com.hubwise.books.narration.SleepTimer
import com.hubwise.books.narration.VoiceInstaller
import com.hubwise.books.narration.VoiceSource
import com.hubwise.books.ui.AppViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.OffsetDateTime

/**
 * Prints da ficha da Play Store: biblioteca com clássicos em domínio público e texto de verdade
 * (Dom Casmurro, cap. I), sem dados de teste. Saída em build/loja/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class LojaScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val tmp = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: AppDatabase

    private fun at(iso: String) = OffsetDateTime.parse(iso).toInstant().toEpochMilli()
    private fun ch(id: String, vararg list: Pair<String, Int>) = list.mapIndexed { i, (t, s) -> Chapter("$id-c${i + 1}", t, s) }

    private fun book(
        id: String, title: String, author: String, hue: Int, motif: CoverMotif, chapters: List<Chapter>,
        pos: Position = Position(0, 0), played: Long? = null, completed: Boolean = false, fav: Boolean = false,
        shelf: Shelf = Shelf.NONE, order: Long = 0, imported: String, format: BookFormat = BookFormat.EPUB,
    ) = Book(
        id, title, author, Category.LITERATURA, format, "$id.epub", 420, 240, at(imported), CoverArt(hue, motif), chapters,
        BookStatus.READY, VoiceId.FABER, 1.0f, fav, pos, played, completed, "hash-$id", shelf, order,
    )

    private val books = listOf(
        book(
            "dom-casmurro", "Dom Casmurro", "Machado de Assis", 238, CoverMotif.ARCS,
            ch(
                "dom-casmurro",
                "I · Do título" to 250, "II · Do livro" to 455, "III · A denúncia" to 560, "IV · Um dever amaríssimo" to 345,
                "V · O agregado" to 495, "VI · Tio Cosme" to 410, "VII · D. Glória" to 545, "VIII · É tempo!" to 220,
                "IX · A ópera" to 690, "X · Aceito a teoria" to 385, "XI · A promessa" to 300, "XII · Na varanda" to 420,
            ),
            pos = Position(0, 60, 2), played = at("2026-12-11T08:10:00-03:00"), fav = true, imported = "2026-12-01T19:24:00-03:00",
        ),
        book(
            "memorias-postumas", "Memórias Póstumas de Brás Cubas", "Machado de Assis", 300, CoverMotif.WAVES,
            ch("memorias-postumas", "Ao leitor" to 120, "I · Óbito do autor" to 480, "II · O emplasto" to 390, "III · Genealogia" to 360, "IV · A ideia fixa" to 420),
            pos = Position(2, 100), played = at("2026-12-09T21:00:00-03:00"), imported = "2026-12-03T10:00:00-03:00",
        ),
        book(
            "iracema", "Iracema", "José de Alencar", 150, CoverMotif.LINES,
            ch("iracema", "I" to 300, "II" to 420, "III" to 380, "IV" to 400),
            shelf = Shelf.QUEUE, order = 1, imported = "2026-12-05T09:00:00-03:00",
        ),
        book(
            "os-maias", "Os Maias", "Eça de Queirós", 20, CoverMotif.SUN,
            ch("os-maias", "I" to 900, "II" to 840, "III" to 960),
            shelf = Shelf.QUEUE, order = 2, imported = "2026-12-06T09:00:00-03:00",
        ),
        book(
            "o-cortico", "O Cortiço", "Aluísio Azevedo", 30, CoverMotif.SUN,
            ch("o-cortico", "I" to 700, "II" to 650),
            pos = Position(1, 650), played = at("2026-12-04T22:00:00-03:00"), completed = true, fav = true, imported = "2026-11-28T09:00:00-03:00",
        ),
        book(
            "a-moreninha", "A Moreninha", "Joaquim Manuel de Macedo", 330, CoverMotif.ARCS,
            ch("a-moreninha", "I · Aposta imprudente" to 520, "II · Fabrício em apuros" to 480),
            imported = "2026-12-08T09:00:00-03:00",
        ),
    )

    private val capituloI = """
        I

        Do título

        Uma noite destas, vindo da cidade para o Engenho Novo, encontrei no trem da Central um rapaz aqui do bairro, que eu conheço de vista e de chapéu. Cumprimentou-me, sentou-se ao pé de mim, falou da lua e dos ministros, e acabou recitando-me versos. A viagem era curta, e os versos pode ser que não fossem inteiramente maus. Sucedeu, porém, que, como eu estava cansado, fechei os olhos três ou quatro vezes; tanto bastou para que ele interrompesse a leitura e metesse os versos no bolso.

        — Continue, disse eu acordando.

        — Já acabei, murmurou ele.

        — São muito bonitos.

        Vi-lhe fazer um gesto para tirá-los outra vez do bolso, mas não passou do gesto; estava amuado. No dia seguinte entrou a dizer de mim nomes feios, e acabou alcunhando-me Dom Casmurro. Os vizinhos, que não gostam dos meus hábitos reclusos e calados, deram curso à alcunha, que afinal pegou. Nem por isso me zanguei.

        Não consultes dicionários. Casmurro não está aqui no sentido que eles lhe dão, mas no que lhe pôs o vulgo de homem calado e metido consigo. Dom veio por ironia, para atribuir-me fumos de fidalgo. Tudo por estar cochilando! Também não achei melhor título para a minha narração; se não tiver outro daqui até ao fim do livro, vai este mesmo.
    """.trimIndent()

    private fun start() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
        val prefs = PrefsRepository(PreferenceDataStoreFactory.create(scope = scope) { java.io.File(tmp.root, "p.preferences_pb") })
        runBlocking {
            prefs.setOnboardingDone()
            prefs.setUserName("Ana")
        }
        val text = TextStore(tmp.newFolder("texto"))
        val repo = BookRepository(db.bookDao(), prefs, text, demoBooks = books)
        text.save("dom-casmurro", listOf(RawChapter("I · Do título", capituloI)) + List(11) { RawChapter("x", "Capítulo.\n\nTexto.") })
        val noVoice = object : VoiceSource {
            override fun list(path: String) = emptyList<String>()
            override fun open(path: String) = throw java.io.FileNotFoundException(path)
        }
        val narrator = Narrator(ctx, text, repo, VoiceInstaller(noVoice, tmp.newFolder("voz"), "t", 1))
        val timer = SleepTimer(scope, onExpire = { narrator.pause() }, setChapterEnd = { narrator.pauseAtChapterEnd = it })
        val listening = com.hubwise.books.data.ListeningLog(db.listeningDao(), scope, today = { java.time.LocalDate.of(2026, 12, 11) })
        val vm = AppViewModel(
            prefs, repo, narrator = narrator, sleepTimer = timer,
            pronunciations = com.hubwise.books.data.PronunciationRepository(db.pronunciationDao()),
            listening = listening, today = { java.time.LocalDate.of(2026, 12, 11) },
        )
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent { HubWiseBooksApp(vm) }
        compose.mainClock.autoAdvance = false
        compose.waitUntil(10_000) {
            compose.mainClock.advanceTimeByFrame()
            compose.onAllNodes(hasContentDescription("HubWise Books. Toque para continuar")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("HubWise Books. Toque para continuar").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.autoAdvance = true
        waitFor("Olá, Ana!")
    }

    @After fun tearDown() {
        compose.activityRule.scenario.close()
        db.close()
        scope.cancel()
    }

    private fun waitFor(t: String, substring: Boolean = false, desc: Boolean = false) {
        val end = System.currentTimeMillis() + 10_000
        while (true) {
            compose.waitForIdle()
            val m = if (desc) hasContentDescription(t, substring = substring) else hasText(t, substring = substring)
            if (compose.onAllNodes(m).fetchSemanticsNodes().isNotEmpty()) break
            if (System.currentTimeMillis() > end) throw AssertionError("não apareceu: $t")
            Thread.sleep(50)
        }
        Thread.sleep(400); compose.waitForIdle()
    }

    private fun shot(name: String) {
        val out = java.io.File("build/loja").apply { mkdirs() }
        compose.waitForIdle()
        compose.runOnUiThread {
            val v = compose.activity.window.decorView
            val bmp = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(bmp))
            java.io.File(out, "$name.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun prints_da_loja() {
        start()
        shot("1-inicio")
        compose.onNodeWithText("Continuar").performClick()
        waitFor("TOCANDO AGORA")
        shot("2-player")
        compose.onNodeWithContentDescription("Texto do livro").performSemanticsAction(SemanticsActions.OnClick)
        waitFor("Engenho Novo", substring = true)
        shot("3-texto")
        // a folha de capítulos abre em outra janela (não sai no print): os capítulos vão pela tela de detalhes
        compose.onNodeWithContentDescription("Detalhes do livro").performSemanticsAction(SemanticsActions.OnClick)
        waitFor("Capítulos")
        compose.onNode(androidx.compose.ui.test.hasScrollAction()).performTouchInput { swipeUp(durationMillis = 400) }
        Thread.sleep(600); compose.waitForIdle()
        shot("4-capitulos")
    }

    @Test fun prints_biblioteca_e_importar() {
        start()
        compose.onNode(hasText("Biblioteca") and hasClickAction()).performClick()
        waitFor("livros · Mais recentes", substring = true)
        shot("5-biblioteca")
        compose.onNode(hasText("Início") and hasClickAction()).performClick()
        waitFor("Olá, Ana!")
        compose.onNodeWithContentDescription("Importar livro").performSemanticsAction(SemanticsActions.OnClick)
        waitFor("Selecionar arquivo")
        shot("6-importar")
    }
}
