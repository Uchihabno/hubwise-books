package com.hubwise.books.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hubwise.books.HubWiseBooksApp
import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.data.ThemeMode
import com.hubwise.books.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Gera capturas das telas do A1 em build/capturas/ (para revisão visual,
 * sem emulador). Não compara pixels: só desenha e salva.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val tmp = TemporaryFolder()
    private val out = File(System.getProperty("user.dir"), "build/capturas").apply { mkdirs() }

    private fun shot(name: String) {
        compose.waitForIdle()
        compose.runOnUiThread {
            val v = compose.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(bmp))
            File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun waitFor(text: String, substring: Boolean = false, desc: Boolean = false) = compose.waitUntil(10_000) {
        val m = if (desc) hasContentDescription(text) else hasText(text, substring = substring)
        compose.onAllNodes(m).fetchSemanticsNodes().isNotEmpty()
    }

    private fun start(onboardingDone: Boolean, theme: ThemeMode = ThemeMode.DARK, demo: Boolean = true, seed: suspend (BookRepository, PrefsRepository) -> Unit = { _, _ -> }): PrefsRepository {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val prefs = PrefsRepository(PreferenceDataStoreFactory.create(scope = scope) { File(tmp.root, "p.preferences_pb") })
        runBlocking {
            if (onboardingDone) prefs.setOnboardingDone()
            prefs.setTheme(theme)
        }
        val repo = if (demo) BookRepository(db.bookDao(), prefs) else BookRepository(db.bookDao(), prefs, demoBooks = emptyList())
        runBlocking { seed(repo, prefs) }
        val vm = AppViewModel(prefs, repo)
        // a Activity genérica do teste tem barra de título; o tema do app não tem
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.mainClock.autoAdvance = false
        compose.setContent { HubWiseBooksApp(vm) }
        return prefs
    }

    private fun passSplash() {
        compose.waitUntil(10_000) {
            compose.mainClock.advanceTimeByFrame() // relógio parado: avançamos um quadro por vez
            compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("HubWise Books. Toque para continuar")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("HubWise Books. Toque para continuar").performClick()
        compose.mainClock.autoAdvance = true
    }

    @Test fun capturas_inicio_e_apresentacao() {
        start(onboardingDone = false)
        compose.waitUntil(10_000) {
            compose.mainClock.advanceTimeByFrame() // relógio parado: avançamos um quadro por vez
            compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("HubWise Books. Toque para continuar")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.mainClock.advanceTimeBy(1600) // meio da animação, tudo já visível
        shot("01-abertura")
        compose.mainClock.autoAdvance = true // a abertura sai sozinha
        waitFor("1 de 3"); compose.mainClock.autoAdvance = false; compose.mainClock.advanceTimeBy(600); shot("02-apresentacao-1"); compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Avançar").performClick(); waitFor("2 de 3"); compose.mainClock.autoAdvance = false; compose.mainClock.advanceTimeBy(800); shot("03-apresentacao-2"); compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Avançar").performClick(); waitFor("3 de 3"); compose.mainClock.autoAdvance = false; compose.mainClock.advanceTimeBy(800); shot("04-apresentacao-3"); compose.mainClock.autoAdvance = true
    }

    @Test fun capturas_abas_escuro() {
        start(onboardingDone = true)
        passSplash()
        waitFor("Dom Casmurro"); shot("05-inicio")
        compose.onNodeWithText("Biblioteca").performClick(); waitFor("4 livros · Mais recentes"); shot("06-biblioteca")
        compose.onNodeWithText("Perfil").performClick(); waitFor("Tema escuro"); shot("08-perfil")
    }

    @Test fun capturas_a2() {
        start(onboardingDone = true)
        passSplash()
        waitFor("Dom Casmurro")
        compose.onNodeWithText("Biblioteca").performClick(); waitFor("4 livros · Mais recentes")
        compose.onNodeWithContentDescription("Mostrar em lista").performClick(); waitFor("Mostrar em grade", desc = true); shot("14-biblioteca-lista")
        compose.onNodeWithTag("busca").performTextInput("memorias"); waitFor("1 livro · Mais recentes"); shot("15-busca")
        compose.onNodeWithContentDescription("Limpar busca").performClick(); waitFor("4 livros · Mais recentes")
        compose.onNodeWithText("Dom Casmurro").performClick(); waitFor("Capítulos"); shot("16-detalhes")
        compose.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("X · Aceito a teoria", substring = true)); shot("17-detalhes-capitulos")
        // tocar na aba em que já estou volta ao começo dela
        compose.onNode(hasText("Biblioteca") and hasClickAction()).performClick()
        waitFor("4 livros · Mais recentes")
        compose.onNodeWithText("Memórias Póstumas de Brás Cubas").performClick(); waitFor("Capítulos"); shot("18-detalhes-sem-narracao")
        compose.onNodeWithText("Início").performClick(); waitFor("Olá!")
        // a Início pode ter guardado a rolagem: volta até o "Continuar"
        compose.onNode(hasScrollAction() and hasAnyDescendant(hasText("Olá!"))).performScrollToNode(hasText("Continuar"))
        compose.onNodeWithText("Continuar").performClick(); waitFor("não tem texto para ler", substring = true); shot("19-player-tela-cheia")
    }

    @Test fun captura_importar() {
        start(onboardingDone = true)
        passSplash()
        waitFor("Dom Casmurro")
        compose.onNodeWithText("Importar livro").performClick()
        waitFor("Escolha um livro para ouvir"); shot("20-importar")
    }

    // UX 2.0 · Perfil em grupos e a sub-tela do padrão (a tela Narração saiu)
    @Test fun captura_narracao() {
        start(onboardingDone = true)
        passSplash()
        waitFor("Dom Casmurro")
        compose.onNode(hasText("Perfil") and hasClickAction()).performClick(); waitFor("Voz e velocidade padrão")
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Sobre o app")); shot("24-perfil-grupos")
        compose.onNodeWithText("Voz e velocidade padrão").performClick(); waitFor("Velocidade padrão"); shot("25-voz-padrao")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitFor("Sobre o app")
        compose.onNodeWithText("Sobre o app").performClick(); waitFor("Sua privacidade"); Thread.sleep(300); compose.waitForIdle(); shot("26-sobre")
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Licenças de código aberto")); Thread.sleep(300); compose.waitForIdle(); shot("26a-sobre-fim")
        compose.onNodeWithText("Licenças de código aberto").performClick(); waitFor("espeak-ng (pronúncia)"); shot("26b-licencas")
        compose.onNodeWithText("espeak-ng (pronúncia)").performClick(); waitFor("GNU GENERAL PUBLIC LICENSE", substring = true); shot("27-licenca")
    }

    // UX 2.0 · capa real (imagem gravada como se viesse do EPUB) no Início e no Player em tela cheia
    @Test fun capturas_ux2_capa_real() {
        val dir = java.io.File(androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir, "capas").apply { deleteRecursively() }
        val store = com.hubwise.books.importer.TextStore(dir)
        val bmp = android.graphics.Bitmap.createBitmap(400, 600, android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bmp).apply {
            drawColor(android.graphics.Color.rgb(120, 40, 30))
            drawCircle(200f, 260f, 120f, android.graphics.Paint().apply { color = android.graphics.Color.rgb(230, 190, 90) })
        }
        val bytes = java.io.ByteArrayOutputStream().also { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
        org.junit.Assert.assertTrue(store.saveCover("dom-casmurro", bytes))
        com.hubwise.books.ui.components.Covers.store = store
        com.hubwise.books.ui.components.Covers.changed()
        try {
            start(onboardingDone = true)
            passSplash()
            waitFor("Dom Casmurro"); Thread.sleep(600); compose.waitForIdle(); shot("40-inicio-capa-real")
            compose.onNodeWithText("Continuar").performClick(); waitFor("TOCANDO AGORA"); Thread.sleep(600); compose.waitForIdle(); shot("41-player-tela-cheia")
        } finally {
            com.hubwise.books.ui.components.Covers.store = null
            com.hubwise.books.ui.components.Covers.changed()
        }
    }

    @Test fun capturas_tema_claro() {
        start(onboardingDone = true, theme = ThemeMode.LIGHT)
        passSplash()
        waitFor("Dom Casmurro"); shot("09-inicio-claro")
        compose.onNodeWithText("Biblioteca").performClick(); waitFor("4 livros · Mais recentes"); shot("10-biblioteca-claro")
        compose.onNodeWithText("Perfil").performClick(); waitFor("Tema escuro"); shot("11-perfil-claro")
    }

    @Config(qualifiers = "w320dp-h568dp-xhdpi") // celular pequeno
    @Test fun captura_apresentacao_tela_pequena() {
        start(onboardingDone = false)
        passSplash()
        waitFor("1 de 3"); compose.mainClock.autoAdvance = false; compose.mainClock.advanceTimeBy(600); shot("12-apresentacao-tela-pequena")
    }

    // MEL-01 · etiquetas de status na grade e na lista, e o filtro "Na fila"
    @Test fun capturas_status_de_leitura() {
        start(onboardingDone = true)
        passSplash()
        waitFor("Dom Casmurro")
        compose.onNode(hasText("Biblioteca") and hasClickAction()).performClick(); waitFor("4 livros · Mais recentes")
        compose.onNodeWithContentDescription("Mais ações: Memórias Póstumas de Brás Cubas").performClick(); waitFor("Adicionar à fila")
        compose.onNodeWithText("Adicionar à fila").performClick(); Thread.sleep(600); compose.waitForIdle()
        shot("50-biblioteca-status")
        compose.onNodeWithContentDescription("Mostrar em lista").performClick()
        Thread.sleep(1500); compose.waitForIdle(); Thread.sleep(600); compose.waitForIdle()
        shot("51-lista-status")
    }

    // MEL-03 · capítulos como no sumário do livro (partes, começo do livro recolhido)
    @Test fun capturas_sumario() {
        start(onboardingDone = true) { repo, prefs ->
            val ex = com.hubwise.books.importer.EpubReader.read(com.hubwise.books.importer.sumarioEpub())
            val b = com.hubwise.books.importer.Importer.toBook(
                ex.copy(title = "O Livro do Sumário", author = "Autora Teste"),
                com.hubwise.books.importer.BookFileFormat.EPUB, "s.epub", 9000, "abcdef1234567890", 5L,
            )
            repo.add(b.copy(position = com.hubwise.books.domain.Position(3, 10, 1), lastPlayedAt = 10L))
            prefs.setPlayerBook(b.id)
        }
        passSplash()
        waitFor("O Livro do Sumário", substring = true)
        compose.onNode(hasText("Biblioteca") and hasClickAction()).performClick(); Thread.sleep(800); compose.waitForIdle()
        compose.onAllNodes(hasText("O Livro do Sumário")).onFirst().performClick()
        waitFor("Capítulo 2 · Primeira Parte"); Thread.sleep(400); compose.waitForIdle()
        shot("60-player-topo-com-parte")
        compose.onNodeWithContentDescription("Detalhes do livro").performClick()
        waitFor("Primeira Parte"); Thread.sleep(400); compose.waitForIdle()
        compose.onRoot().performTouchInput { swipeUp() }; Thread.sleep(400); compose.waitForIdle()
        shot("61-detalhes-sumario")
        compose.onNodeWithText("Início do livro (1)").performClick(); Thread.sleep(300); compose.waitForIdle()
        shot("62-detalhes-inicio-aberto")
    }

    // MEL-05/06 · nome na primeira abertura, abas da Biblioteca, nome no Perfil
    @Test fun capturas_nome_e_abas() {
        start(onboardingDone = false)
        passSplash()
        waitFor("Pular"); compose.onNodeWithText("Pular").performClick()
        waitFor("Como podemos te chamar?"); Thread.sleep(300); compose.waitForIdle()
        shot("70-nome-primeira-abertura")
        compose.onNodeWithText("Seu nome").performTextInput("Ana")
        compose.onNodeWithText("Continuar").performClick()
        waitFor("Olá, Ana!"); Thread.sleep(400); compose.waitForIdle()
        shot("71-inicio-com-nome")
        compose.onNode(hasText("Biblioteca") and hasClickAction()).performClick(); waitFor("livros · Mais recentes", substring = true)
        Thread.sleep(300); compose.waitForIdle()
        shot("72-biblioteca-abas")
        compose.onNode(hasText("Perfil") and hasClickAction()).performClick(); waitFor("Seu nome")
        compose.onNodeWithText("Seu nome").performClick(); waitFor("Salvar"); Thread.sleep(300); compose.waitForIdle()
        shot("73-perfil-nome")
    }

    // primeira abertura de verdade: sem livros de exemplo
    @Test fun captura_inicio_vazio() {
        start(onboardingDone = true, demo = false)
        passSplash()
        waitFor("Importar livro"); Thread.sleep(400); compose.waitForIdle()
        compose.onNodeWithText("Continue ouvindo").assertDoesNotExist()
        compose.onNodeWithText("Minha biblioteca").assertDoesNotExist()
        shot("74-inicio-vazio")
    }
}
