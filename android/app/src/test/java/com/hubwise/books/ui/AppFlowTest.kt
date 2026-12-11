package com.hubwise.books.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hubwise.books.HubWiseBooksApp
import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.data.ThemeMode
import com.hubwise.books.data.local.AppDatabase
import com.hubwise.books.ui.splash.SPLASH_MS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fluxo de telas do A1 rodando no computador (Robolectric + Compose):
 * abertura → apresentação → abas, voltar do sistema e tema.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-xxhdpi") // tamanho de um celular comum
class AppFlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val tmp = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: AppDatabase
    private lateinit var prefs: PrefsRepository

    // Fecha a tela ANTES do banco: fechar o banco com a tela ainda viva gerava
    // erros "soltos" que vazavam para o teste seguinte.
    @After fun tearDown() {
        compose.activityRule.scenario.close()
        db.close()
        scope.cancel()
    }

    private fun start(onboardingDone: Boolean = false) {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
        prefs = PrefsRepository(PreferenceDataStoreFactory.create(scope = scope) { java.io.File(tmp.root, "p.preferences_pb") })
        if (onboardingDone) runBlocking { prefs.setOnboardingDone() }
        val vm = AppViewModel(prefs, BookRepository(db.bookDao(), prefs))
        compose.setContent { HubWiseBooksApp(vm) }
    }

    private fun waitFor(text: String) = compose.waitUntil(10_000) {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    private val splash = "HubWise Books. Toque para continuar"

    private fun waitForSplash() = compose.waitUntil(10_000) {
        compose.onAllNodesWithContentDescription(splash).fetchSemanticsNodes().isNotEmpty()
    }

    private fun skipSplash() {
        compose.mainClock.autoAdvance = false // segura o relógio para a abertura não sair sozinha
        waitForSplash()
        compose.onNodeWithContentDescription(splash).performClick()
        compose.mainClock.autoAdvance = true
    }

    @Test fun toque_pula_a_abertura_na_hora() {
        start()
        compose.mainClock.autoAdvance = false
        waitForSplash()
        compose.onNodeWithContentDescription(splash).performClick()
        compose.mainClock.advanceTimeBy(100) // bem menos que os 2,4 s
        compose.onNodeWithText("1 de 3").assertExists()
    }

    @Test fun aba_continua_a_mesma_ao_girar_a_tela() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
        prefs = PrefsRepository(PreferenceDataStoreFactory.create(scope = scope) { java.io.File(tmp.root, "p.preferences_pb") })
        runBlocking { prefs.setOnboardingDone() }
        val vm = AppViewModel(prefs, BookRepository(db.bookDao(), prefs))
        val restore = StateRestorationTester(compose)
        restore.setContent { HubWiseBooksApp(vm) }
        skipSplash()
        waitFor("Olá!")
        compose.onNodeWithText("Biblioteca").performClick()
        waitFor("4 livros · Mais recentes")
        restore.emulateSavedInstanceStateRestore() // o que acontece ao girar a tela
        waitFor("4 livros · Mais recentes")
        compose.onNodeWithText("Olá!").assertDoesNotExist()
    }

    @Test fun abertura_mostra_marca_e_sai_sozinha() {
        start()
        compose.mainClock.autoAdvance = false
        waitForSplash()
        compose.onNodeWithText("1 de 3").assertDoesNotExist()
        // sem tocar: passados 2,4 s a abertura sai sozinha
        compose.mainClock.advanceTimeBy(SPLASH_MS + 100)
        compose.mainClock.autoAdvance = true
        waitFor("1 de 3")
    }

    @Test fun apresentacao_avancar_ate_comecar_agora() {
        start()
        skipSplash()
        waitFor("1 de 3")
        compose.onNodeWithText("Seus livros ganham voz.").assertExists()
        compose.onNodeWithText("Avançar").performClick()
        waitFor("2 de 3")
        compose.onNodeWithText("Uma experiência personalizada.").assertExists()
        compose.onNodeWithText("Avançar").performClick()
        waitFor("3 de 3")
        compose.onNodeWithText("Pular").assertDoesNotExist()
        compose.onNodeWithContentDescription("Voltar").performClick()
        waitFor("2 de 3")
        compose.onNodeWithText("Avançar").performClick()
        waitFor("Começar agora")
        compose.onNodeWithText("Começar agora").performClick()
        // MEL-06: depois dos slides, o nome (opcional)
        waitFor("Como podemos te chamar?")
        compose.onNodeWithText("Continuar sem nome").assertExists()
        compose.onNodeWithText("Seu nome").performTextInput("  Ana   Clara ")
        compose.onNodeWithText("Continuar").performClick()
        waitFor("Olá, Ana Clara!")
        assertEquals("Ana Clara", runBlocking { prefs.prefs.first().userName })
        assertTrue(runBlocking { prefs.prefs.first().onboardingDone })
    }

    @Test fun apresentacao_arrastar_e_pontos() {
        start()
        skipSplash()
        waitFor("1 de 3")
        compose.onNode(hasScrollAction()).performTouchInput { swipeLeft() }
        waitFor("2 de 3")
        compose.waitForIdle() // espera o deslize terminar
        compose.onNodeWithContentDescription("Slide 3: Continue de onde parou.").performClick()
        waitFor("3 de 3")
    }

    @Test fun pular_apresentacao_leva_ao_inicio() {
        start()
        skipSplash()
        waitFor("Pular")
        compose.onNodeWithText("Pular").performClick()
        waitFor("Como podemos te chamar?")
        compose.onNodeWithText("Agora não").performClick()
        waitFor("Olá!")
        assertEquals("", runBlocking { prefs.prefs.first().userName })
        assertTrue(runBlocking { prefs.prefs.first().onboardingDone })
    }

    @Test fun apresentacao_nao_volta_depois_de_vista() {
        start(onboardingDone = true)
        skipSplash()
        waitFor("Olá!")
        compose.onNodeWithText("1 de 3").assertDoesNotExist()
    }

    @Test fun inicio_mostra_continue_ouvindo_com_dados_do_banco() {
        start(onboardingDone = true)
        skipSplash()
        waitFor("Dom Casmurro")
        waitFor("32% · faltam 39min") // 2.940 s restantes em 1,25x
    }

    @Test fun abas_e_botao_voltar_do_sistema() {
        start(onboardingDone = true)
        skipSplash()
        waitFor("Olá!")
        compose.onNodeWithText("Biblioteca").performClick()
        waitFor("4 livros · Mais recentes")
        compose.onNodeWithContentDescription("Aguardando narração", substring = true).assertExists() // o bloco do livro é lido inteiro
        compose.onNode(hasText("Perfil") and hasClickAction()).performClick()
        waitFor("Seu tempo ouvindo")
        // UX 2.0 · D1: a barra tem 3 abas (o Player abre pelo mini player)
        compose.onNodeWithText("Player").assertDoesNotExist()
        // voltar de qualquer aba leva ao Início
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitFor("Olá!")
        // no Início, voltar fecha o app
        var finishing = false
        compose.activityRule.scenario.onActivity {
            it.onBackPressedDispatcher.onBackPressed()
            finishing = it.isFinishing
        }
        assertTrue(finishing)
    }

    @Test fun tema_claro_e_escuro_pelo_perfil() {
        start(onboardingDone = true)
        skipSplash()
        waitFor("Olá!")
        compose.onNodeWithText("Perfil").performClick()
        waitFor("Tema escuro")
        // a linha inteira é uma chave só (Role.Switch): o TalkBack lê "Tema escuro, ligado"
        val row = compose.onNodeWithText("Tema escuro")
        row.assertIsOn()
        row.performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(hasText("Tema escuro") and isOff()).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(ThemeMode.LIGHT, runBlocking { prefs.prefs.first().theme })
        compose.onNodeWithText("Tema escuro").performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(hasText("Tema escuro") and isOn()).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(ThemeMode.DARK, runBlocking { prefs.prefs.first().theme })
    }

}
