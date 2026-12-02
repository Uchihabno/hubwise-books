package com.hubwise.books.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hubwise.books.HubWiseBooksApp
import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.data.local.AppDatabase
import com.hubwise.books.domain.LibraryView
import com.hubwise.books.domain.VoiceId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.hubwise.books.importer.RawChapter
import com.hubwise.books.importer.TextStore
import com.hubwise.books.narration.Narrator
import com.hubwise.books.narration.SleepMode
import com.hubwise.books.narration.SleepTimer
import com.hubwise.books.narration.VoiceInstaller
import com.hubwise.books.narration.VoiceSource

/**
 * A5 · tela do Player (protótipo), folhas e mini player. O motor de voz não roda
 * no computador: aqui só o que não depende do som (texto salvo, posição, timer, telas).
 */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class PlayerFlowTest {
    private fun SemanticsNodeInteraction.click() = performSemanticsAction(SemanticsActions.OnClick)

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val tmp = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: AppDatabase
    private lateinit var prefs: PrefsRepository
    private lateinit var repo: BookRepository
    private lateinit var vm: AppViewModel
    private lateinit var timer: SleepTimer
    private lateinit var listening: com.hubwise.books.data.ListeningLog

    @Before fun start() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
        prefs = PrefsRepository(PreferenceDataStoreFactory.create(scope = scope) { java.io.File(tmp.root, "p.preferences_pb") })
        runBlocking { prefs.setOnboardingDone() }
        val text = TextStore(tmp.newFolder("texto"))
        repo = BookRepository(db.bookDao(), prefs, text)
        // o Dom Casmurro de exemplo ganha texto (10 capítulos), como se tivesse sido importado
        text.save("dom-casmurro", List(10) { i -> RawChapter("Cap $i", "Capítulo $i\n\n" + (1..40).chunked(5).joinToString("\n\n") { g -> g.joinToString(" ") { "Frase número $it do capítulo $i." } }) })
        val noVoice = object : VoiceSource {
            override fun list(path: String) = emptyList<String>()
            override fun open(path: String) = throw java.io.FileNotFoundException(path)
        }
        val narrator = Narrator(ctx, text, repo, VoiceInstaller(noVoice, tmp.newFolder("voz"), "t", 1))
        timer = SleepTimer(scope, onExpire = { narrator.pause() }, setChapterEnd = { narrator.pauseAtChapterEnd = it })
        listening = com.hubwise.books.data.ListeningLog(db.listeningDao(), scope, today = { java.time.LocalDate.of(2026, 11, 26) })
        vm = AppViewModel(
            prefs, repo, narrator = narrator, sleepTimer = timer,
            pronunciations = com.hubwise.books.data.PronunciationRepository(db.pronunciationDao()),
            listening = listening,
            today = { java.time.LocalDate.of(2026, 11, 26) },
        )
        compose.setContent { HubWiseBooksApp(vm) }
        compose.mainClock.autoAdvance = false
        compose.waitUntil(10_000) {
            compose.mainClock.advanceTimeByFrame()
            compose.onAllNodes(hasContentDescription("HubWise Books. Toque para continuar")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("HubWise Books. Toque para continuar").click()
        compose.mainClock.autoAdvance = true
        waitFor("Olá, Bruno!")
    }

    @After fun tearDown() {
        compose.activityRule.scenario.close()
        db.close()
        scope.cancel()
    }

    private fun eventually(timeoutMs: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (true) {
            compose.waitForIdle()
            if (condition()) return
            if (System.currentTimeMillis() > end) throw AssertionError("condição não atendida em $timeoutMs ms")
            Thread.sleep(50)
        }
    }

    private fun waitFor(text: String, substring: Boolean = false) {
        eventually { compose.onAllNodes(hasText(text, substring = substring)).fetchSemanticsNodes().isNotEmpty() }
        Thread.sleep(300); compose.waitForIdle()
    }

    private fun waitForDesc(desc: String, substring: Boolean = false) {
        eventually { compose.onAllNodes(hasContentDescription(desc, substring = substring)).fetchSemanticsNodes().isNotEmpty() }
        Thread.sleep(300); compose.waitForIdle()
    }

    private fun book() = runBlocking { db.bookDao().getBook("dom-casmurro") }!!.book

    private fun openPlayer() {
        compose.onNodeWithText("Continuar").performClick()
        waitFor("TOCANDO AGORA")
    }

    @Test fun player_tem_os_controles_do_prototipo() {
        openPlayer()
        waitForDesc("Ouvir")
        listOf(
            "Capítulo anterior", "Voltar 15 segundos", "Avançar 30 segundos", "Próximo capítulo",
            "Capítulos", "Texto do livro", "Timer de desligamento", "Detalhes do livro", "Remover dos favoritos",
            "Minimizar o player",
        ).forEach { compose.onNodeWithContentDescription(it).assertExists() }
        compose.onAllNodesWithText("IV · Um dever amaríssimo", substring = true).onFirst().assertExists() // o capítulo como o livro chama
        compose.onNodeWithText("Faltam", substring = true).assertExists()
        compose.onNodeWithContentDescription("Voz e velocidade: ", substring = true).assertExists()
        // UX 2.0 · D1: tela cheia, sem barra inferior nem mini player
        compose.onNodeWithText("Biblioteca").assertDoesNotExist()
    }

    @Test fun minimizar_volta_para_onde_estava() {
        openPlayer()
        compose.onNodeWithContentDescription("Minimizar o player").performSemanticsAction(SemanticsActions.OnClick)
        waitFor("Olá, Bruno!")
        waitForDesc("Abrir player: Dom Casmurro")
    }

    @Test fun timer_escolhido_aparece_no_botao() {
        openPlayer()
        compose.onNodeWithContentDescription("Timer de desligamento").performClick()
        waitFor("A leitura pausa sozinha.")
        compose.onNodeWithText("30 minutos").click()
        // o relógio já está correndo: 30:00, 29:59…
        waitForDesc("Timer de desligamento: ", substring = true)
        assertEquals(SleepMode.MINUTES, vm.sleep.value.mode)
        assertEquals(30, vm.sleep.value.chosenMin)
        compose.onNode(hasContentDescription("Timer de desligamento: ", substring = true)).performClick()
        waitFor("Pausa em", substring = true)
        compose.onNodeWithText("Fim do capítulo").click()
        waitForDesc("Timer de desligamento: Fim do cap.")
    }

    @Test fun velocidade_pela_folha_vale_para_o_livro() {
        openPlayer()
        compose.onNodeWithContentDescription("Voz e velocidade: ", substring = true).performClick()
        waitFor("Vale para este livro, na hora.")
        // a voz do livro também fica aqui (UX 2.0 · D2); a Santa ainda não pode ser escolhida
        compose.onNode(hasText("Santa") and hasClickAction()).assertIsNotEnabled()
        compose.onNodeWithContentDescription("Aumentar velocidade").click()
        eventually { book().speed == 1.5f }
    }

    @Test fun capitulos_pela_folha_e_avancar_parado_so_muda_a_posicao() {
        openPlayer()
        // parado: +30 s muda só a posição salva (trechos de ~2,4 s → vários trechos à frente)
        val before = book().positionSentence
        compose.onNodeWithContentDescription("Avançar 30 segundos").performClick()
        eventually { book().positionSentence > before }
        val after = book().positionSentence
        // a tela precisa ver a posição nova antes do próximo toque
        eventually { vm.playerBook.value?.position?.sentence == after }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Voltar 15 segundos").performClick()
        eventually { book().positionSentence < after }
        // a lista de capítulos marca o atual
        compose.onNodeWithContentDescription("Capítulos").performClick()
        waitFor("10 no total")
        compose.onNode(hasText("IV · Um dever", substring = true) and hasClickAction()).assertIsSelected()
    }

    private fun shot(name: String) {
        val out = java.io.File("build/capturas").apply { mkdirs() }
        compose.waitForIdle()
        compose.runOnUiThread {
            val v = compose.activity.window.decorView
            val bmp = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(bmp))
            java.io.File(out, "$name.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun capturas_a5() {
        openPlayer()
        waitForDesc("Ouvir")
        shot("30-player")
        compose.onNodeWithContentDescription("Timer de desligamento").performClick()
        waitFor("A leitura pausa sozinha.")
        shot("31-player-timer")
        compose.onNodeWithText("30 minutos").click()
        waitForDesc("Timer de desligamento: ", substring = true)
        compose.onNodeWithContentDescription("Capítulos").performClick()
        waitFor("10 no total")
        shot("32-player-capitulos")
        // o voltar fecha a folha e, depois, minimiza o Player
        compose.activity.onBackPressedDispatcher.let { d -> compose.runOnUiThread { d.onBackPressed() } }
        Thread.sleep(500); compose.waitForIdle()
        if (compose.onAllNodes(hasContentDescription("Minimizar o player")).fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithContentDescription("Minimizar o player").performSemanticsAction(SemanticsActions.OnClick)
        }
        waitFor("Olá, Bruno!")
        compose.onNodeWithText("Biblioteca").click()
        waitForDesc("Abrir player: Dom Casmurro")
        shot("33-mini-player")
    }

    @Test fun texto_sincronizado_destaca_toca_e_lembra() {
        // começo do capítulo IV, com trecho salvo
        runBlocking { repo.update("dom-casmurro") { it.copy(position = com.hubwise.books.domain.Position(3, 0, 0)) } }
        openPlayer()
        compose.onNodeWithContentDescription("Texto do livro").performSemanticsAction(SemanticsActions.OnClick)
        // capítulo IV (índice 3): o título como no livro e os parágrafos; o salvo (0) é o título
        waitFor("Frase número 1 do capítulo 3.", substring = true)
        compose.onNode(hasText("Capítulo 3") and hasStateDescription("Trecho atual neste parágrafo")).assertExists()
        shot("34-player-texto")
        // MEL-02: os 5 primeiros trechos formam um parágrafo só (como no livro)
        compose.onNode(hasText("Frase número 1 do capítulo 3.", substring = true) and hasText("Frase número 5 do capítulo 3.", substring = true)).assertExists()
        // tocar num parágrafo mais à frente leva a leitura até ele (parado: só a posição)
        val alvo = compose.onAllNodes(hasClickAction() and hasText("Frase número 11 do capítulo 3.", substring = true))
        alvo[0].performSemanticsAction(SemanticsActions.OnClick)
        eventually { book().positionSentence > 0 }
        // o dedo rola o texto: a rolagem automática para e aparece o botão para voltar
        compose.onNodeWithContentDescription("Texto do capítulo").performTouchInput { swipeUp() }
        waitFor("Voltar ao trecho atual")
        compose.onNodeWithText("Voltar ao trecho atual").performClick()
        eventually { compose.onAllNodes(hasText("Voltar ao trecho atual")).fetchSemanticsNodes().isEmpty() }
        // tamanho da letra fica salvo
        compose.onNodeWithContentDescription("Letra maior").assertDoesNotExist() // o A−/A/A+ fica no "Aa"
        compose.onNodeWithContentDescription("Tamanho da letra").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("Letra maior").performSemanticsAction(SemanticsActions.OnClick)
        eventually { vm.prefs.value?.textSize == 2 }
        // a escolha Capa/Texto fica salva
        eventually { vm.prefs.value?.playerShowsText == true }
        compose.onNodeWithContentDescription("Texto do livro").performSemanticsAction(SemanticsActions.OnClick)
        eventually { vm.prefs.value?.playerShowsText == false }
    }

    @Test fun dicionario_de_pronuncia_no_perfil() {
        compose.onNodeWithText("Perfil").performSemanticsAction(SemanticsActions.OnClick)
        waitFor("Seu tempo ouvindo")
        compose.onNodeWithText("Pronúncia").performSemanticsAction(SemanticsActions.OnClick)
        waitFor("Nova palavra")
        compose.onNode(hasText("Palavra no livro") and hasSetTextAction()).performTextInput("Wax")
        compose.onNode(hasText("Como deve soar") and hasSetTextAction()).performTextInput("Uéks")
        compose.onNode(hasText("Salvar") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        waitFor("soa como “Uéks”")
        // a mesma palavra de novo (com outra caixa) não duplica
        compose.onNode(hasText("Palavra no livro") and hasSetTextAction()).performTextInput("WAX")
        compose.onNode(hasText("Como deve soar") and hasSetTextAction()).performTextInput("Váks")
        compose.onNode(hasText("Salvar") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        Thread.sleep(1_500); compose.waitForIdle()
        assertEquals(1, vm.pronunciationItems.value.size)
        assertEquals("Uéks", vm.pronunciationItems.value.single().sayAs)
        // o que foi digitado continua no formulário (não foi salvo)
        compose.onNode(hasText("WAX") and hasSetTextAction()).assertExists()
        // tirar do dicionário
        compose.onNodeWithContentDescription("Tirar Wax do dicionário").performSemanticsAction(SemanticsActions.OnClick)
        waitFor("Tirar “Wax” do dicionário?")
        compose.onNode(hasText("Tirar") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        eventually { vm.pronunciationItems.value.isEmpty() }
    }

    @Test fun estatisticas_contam_o_tempo_ouvido() {
        compose.onNodeWithText("Perfil").performSemanticsAction(SemanticsActions.OnClick)
        waitFor("Seu tempo ouvindo")
        listening.add(25.0)
        listening.add(20.0) // passa de 30 s: grava 45
        eventually { vm.stats.value?.todaySec == 45 }
        compose.onNodeWithContentDescription("Últimos 7 dias", substring = true).assertExists()
        compose.onNodeWithContentDescription("Concluídos: ", substring = true).assertExists()
        compose.onNodeWithContentDescription("Na biblioteca", substring = true).assertExists()
    }

    @Test fun mini_player_aparece_fora_do_player_e_abre_o_player() {
        openPlayer()
        compose.onNodeWithContentDescription("Minimizar o player").performSemanticsAction(SemanticsActions.OnClick)
        waitFor("Olá, Bruno!")
        compose.onNodeWithText("Biblioteca").click()
        waitForDesc("Abrir player: Dom Casmurro")
        compose.onNodeWithContentDescription("Tocar").assertExists()
        compose.onNodeWithContentDescription("Abrir player: Dom Casmurro").performClick()
        waitFor("TOCANDO AGORA")
        // no próprio Player o mini player some
        compose.onNodeWithContentDescription("Abrir player: Dom Casmurro").assertDoesNotExist()
    }
}
