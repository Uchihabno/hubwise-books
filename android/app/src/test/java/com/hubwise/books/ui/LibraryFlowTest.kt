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
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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

/** Fluxos do A2: Biblioteca, Detalhes, ações, Descubra e "Ouvir" → Player. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-xxhdpi")
class LibraryFlowTest {
    /**
     * Aciona o "clique" do elemento pela acessibilidade (o mesmo que o TalkBack faz).
     * No Robolectric, toques simulados não chegam às janelas de folhas e diálogos.
     */
    private fun SemanticsNodeInteraction.click() = performSemanticsAction(SemanticsActions.OnClick)

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val tmp = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: AppDatabase
    private lateinit var prefs: PrefsRepository
    private lateinit var vm: AppViewModel

    @Before fun start() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
        prefs = PrefsRepository(PreferenceDataStoreFactory.create(scope = scope) { java.io.File(tmp.root, "p.preferences_pb") })
        runBlocking { prefs.setOnboardingDone() }
        vm = AppViewModel(prefs, BookRepository(db.bookDao(), prefs))
        compose.setContent { HubWiseBooksApp(vm) }
        // passa a abertura
        compose.mainClock.autoAdvance = false
        compose.waitUntil(10_000) {
            compose.mainClock.advanceTimeByFrame()
            compose.onAllNodes(hasContentDescription("HubWise Books. Toque para continuar")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("HubWise Books. Toque para continuar").click()
        compose.mainClock.autoAdvance = true
        waitFor("Olá, Bruno!")
    }

    // Fecha a tela ANTES do banco: fechar o banco com a tela ainda viva gerava
    // erros "soltos" que vazavam para o teste seguinte.
    @After fun tearDown() {
        compose.activityRule.scenario.close()
        db.close()
        scope.cancel()
    }

    /**
     * Espera uma condição dando tempo real entre as tentativas: folhas e
     * diálogos abrem numa janela própria, que o Robolectric só cria depois
     * de um ciclo da fila principal.
     */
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
        settle()
    }

    /** dá tempo para animações de folha/diálogo terminarem antes do próximo toque */
    private fun settle() {
        Thread.sleep(400)
        compose.waitForIdle()
    }

    /** Abre o menu ⋮ de um livro (o clique por acessibilidade funciona mesmo atrás da barra inferior). */
    private fun moreActions(title: String) {
        eventually { compose.onAllNodes(hasContentDescription("Mais ações: $title")).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasContentDescription("Mais ações: $title")).click()
    }

    private fun waitGone(text: String) = eventually {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
    }

    private fun openLibrary() {
        compose.onNodeWithText("Biblioteca").click()
        waitFor("4 livros · Mais recentes")
    }

    @Test fun busca_sem_acento() {
        openLibrary()
        compose.onNodeWithTag("busca").performTextInput("memorias")
        waitFor("1 livro · Mais recentes")
        compose.onNodeWithContentDescription("Memórias Póstumas de Brás Cubas, Machado de Assis", substring = true).assertExists()
        compose.onNodeWithContentDescription("Limpar busca").click()
        waitFor("4 livros · Mais recentes")
        compose.onNodeWithTag("busca").performTextInput("tolkien")
        waitFor("Nenhum livro encontrado")
        compose.onNodeWithText("Limpar filtros").click()
        waitFor("4 livros · Mais recentes")
    }

    @Test fun chip_favoritos_e_ordenacao_ficam_salvos() {
        openLibrary()
        compose.onNodeWithText("Favoritos").click()
        waitFor("2 livros · Mais recentes")
        compose.onNodeWithContentDescription("Ordenar").click()
        waitFor("Ordenar por")
        compose.onNodeWithText("Título (A–Z)").click()
        waitFor("2 livros · Título (A–Z)")
        compose.onNodeWithContentDescription("Mostrar em lista").click()
        eventually { runBlocking { prefs.prefs.first().libraryView } == LibraryView.LIST }
        compose.onNodeWithContentDescription("Mostrar em grade").assertExists()
    }

    @Test fun detalhes_pela_biblioteca_e_voltar() {
        openLibrary()
        compose.onNodeWithContentDescription("Dom Casmurro, Machado de Assis. 32% ouvido").click()
        waitFor("Capítulos")
        compose.onNodeWithText("Continuar").assertExists()
        compose.onNodeWithText("Recomeçar").assertExists()
        compose.onNodeWithText("Voz Faber · 1.25x").assertExists()
        compose.onNodeWithContentDescription("Voltar").click()
        waitFor("4 livros · Mais recentes")
    }

    @Test fun continuar_carrega_o_livro_no_player() {
        compose.onNodeWithText("Continuar").click()
        waitFor("não tem texto para ler", substring = true)
        compose.onNodeWithText("Dom Casmurro").assertExists()
        eventually { runBlocking { prefs.prefs.first().playerBookId } == "dom-casmurro" }
    }

    @Test fun capitulo_diferente_pede_confirmacao() {
        openLibrary()
        compose.onNodeWithContentDescription("Dom Casmurro, Machado de Assis. 32% ouvido").click()
        waitFor("Capítulos")
        compose.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("VI · Tio Cosme", substring = true))
        compose.onNodeWithContentDescription("VI · Tio Cosme", substring = true).click()
        waitFor("Ouvir a partir deste capítulo?")
        compose.onNodeWithText("Ouvir daqui").click()
        waitFor("não tem texto para ler", substring = true)
        waitFor("Capítulo 6 de 10", substring = true)
    }

    @Test fun livro_sem_narracao_abre_a_tela_narracao() {
        openLibrary()
        moreActions("Memórias Póstumas de Brás Cubas")
        waitFor("Configurar narração")
        compose.onNodeWithText("Configurar narração").click()
        waitFor("Salvar escolha")
        compose.onNodeWithText("Memórias Póstumas de Brás Cubas").assertExists()
    }

    @Test fun narracao_salva_voz_velocidade_e_padrao() {
        openLibrary()
        compose.onNodeWithContentDescription("Memórias Póstumas de Brás Cubas, Machado de Assis", substring = true).performClick()
        waitFor("Capítulos")
        compose.onNodeWithText("Configurar narração").performClick()
        waitFor("Salvar escolha")
        compose.onNode(hasText("Faber") and hasClickAction()).click()
        compose.onNodeWithContentDescription("Aumentar velocidade").click()
        waitFor("1.25x")
        waitFor("Duração estimada: 41min em 1.25x") // 3.070 s de narração ÷ 1,25
        compose.onNodeWithText("Usar nos próximos livros").click()
        compose.onNodeWithText("Salvar escolha").click()
        waitFor("Voz Faber e 1.25x salvas", substring = true)
        eventually {
            val b = runBlocking { db.bookDao().getBook("memorias-postumas") }
            b?.book?.voice == "FABER" && b.book.speed == 1.25f
        }
        eventually { runBlocking { prefs.prefs.first() }.let { it.defaultVoice == VoiceId.FABER && it.defaultSpeed == 1.25f } }
        // o Perfil mostra o novo padrão
        compose.onNode(hasText("Perfil") and hasClickAction()).performClick()
        waitFor("Narração padrão")
        compose.onNode(hasText("Faber") and hasClickAction()).assertIsSelected()
    }

    private fun openNarrationOfMemorias() {
        openLibrary()
        moreActions("Memórias Póstumas de Brás Cubas")
        waitFor("Configurar narração")
        compose.onNodeWithText("Configurar narração").click()
        waitFor("Salvar escolha")
    }

    @Test fun reabrir_mostra_a_escolha_salva_e_sem_mudar_o_padrao() {
        openNarrationOfMemorias()
        // A4b: a Santa aparece como premium, mas não pode ser escolhida
        compose.onNodeWithText("Premium · em breve").assertExists()
        compose.onNode(hasText("Santa") and hasClickAction()).assertIsNotEnabled()
        compose.onNode(hasText("Faber") and hasClickAction()).click()
        compose.onNodeWithContentDescription("Aumentar velocidade").click()
        compose.onNodeWithText("Salvar escolha").click() // "Usar nos próximos livros" desligado
        waitFor("Voz Faber e 1.25x salvas", substring = true)
        compose.onNodeWithContentDescription("Memórias Póstumas de Brás Cubas, Machado de Assis", substring = true).click()
        waitFor("Capítulos")
        waitFor("Voz escolhida: Faber · 1.25x (aguardando geração)") // os Detalhes mostram a escolha
        compose.onNodeWithText("Configurar narração").performClick()
        waitFor("Salvar escolha")
        compose.onNode(hasText("Faber") and hasClickAction()).assertIsSelected()
        compose.onNodeWithContentDescription("Velocidade: 1.25x").assertExists()
        // o padrão não mudou
        assertEquals(1f, runBlocking { prefs.prefs.first().defaultSpeed })
    }

    @Test fun toque_duplo_em_salvar_volta_so_uma_tela() {
        openLibrary()
        compose.onNodeWithContentDescription("Memórias Póstumas de Brás Cubas, Machado de Assis", substring = true).performClick()
        waitFor("Capítulos")
        compose.onNodeWithText("Configurar narração").performClick()
        waitFor("Salvar escolha")
        // dois toques na MESMA batida, antes de a tela sair (o dedo é mais rápido que a animação)
        val tap = compose.onNodeWithText("Salvar escolha").fetchSemanticsNode().config[SemanticsActions.OnClick].action
        compose.runOnUiThread {
            tap?.invoke()
            tap?.invoke()
        }
        waitFor("Capítulos") // continua nos Detalhes
        compose.onNodeWithText("4 livros · Mais recentes").assertDoesNotExist()
    }

    @Test fun perfil_toques_rapidos_nao_se_desfazem() {
        compose.onNode(hasText("Perfil") and hasClickAction()).performClick()
        waitFor("Narração padrão")
        compose.onNode(hasText("Faber") and hasClickAction()).click()
        compose.onNodeWithContentDescription("Aumentar velocidade padrão").click()
        compose.onNodeWithContentDescription("Aumentar velocidade padrão").click()
        eventually { runBlocking { prefs.prefs.first() }.let { it.defaultVoice == VoiceId.FABER && it.defaultSpeed == 1.5f } }
    }

    @Test fun livro_do_descubra_nasce_com_o_padrao() {
        // a Santa (premium, não instalada) como padrão gravado vira a Faber
        runBlocking { prefs.setDefaultNarration(VoiceId.SANTA, 1.75f) }
        vm.addFromDiscover(com.hubwise.books.domain.Discover.all.first())
        eventually { runBlocking { db.bookDao().getBook("quincas-borba") }?.book?.let { it.voice == "FABER" && it.speed == 1.75f } == true }
    }

    @Test fun velocidade_tem_limites() {
        openLibrary()
        moreActions("Memórias Póstumas de Brás Cubas")
        waitFor("Configurar narração")
        compose.onNodeWithText("Configurar narração").click()
        waitFor("Salvar escolha")
        repeat(2) { compose.onNodeWithContentDescription("Diminuir velocidade").click() }
        waitFor("0.75x")
        compose.onNodeWithContentDescription("Diminuir velocidade").assertIsNotEnabled() // no limite, desativado
        repeat(5) { compose.onNodeWithContentDescription("Aumentar velocidade").click() }
        waitFor("2.0x")
        compose.onNodeWithContentDescription("Aumentar velocidade").assertIsNotEnabled()
    }

    @Test fun remover_pelo_menu_pede_confirmacao() {
        openLibrary()
        moreActions("O Alienista")
        waitFor("Remover da biblioteca")
        compose.onNodeWithText("Remover da biblioteca").click()
        waitFor("Remover da biblioteca?")
        compose.onNodeWithText("Cancelar").click()
        waitGone("Remover da biblioteca?")
        moreActions("O Alienista")
        waitFor("Remover da biblioteca")
        compose.onNodeWithText("Remover da biblioteca").click()
        waitFor("Remover da biblioteca?")
        compose.onNodeWithText("Remover").click()
        waitFor("3 livros · Mais recentes")
        waitFor("“O Alienista” foi removido")
    }

    @Test fun remover_pelos_detalhes_volta_para_a_lista() {
        openLibrary()
        compose.onNodeWithContentDescription("Dom Casmurro, Machado de Assis. 32% ouvido").click()
        waitFor("Capítulos")
        compose.onNodeWithContentDescription("Mais ações").click()
        waitFor("Remover da biblioteca")
        compose.onNodeWithText("Remover da biblioteca").click()
        waitFor("Remover da biblioteca?")
        compose.onNodeWithText("Remover").click()
        waitFor("3 livros · Mais recentes")
    }

    @Test fun editar_valida_titulo_vazio() {
        openLibrary()
        moreActions("O Alienista")
        waitFor("Editar informações")
        compose.onNodeWithText("Editar informações").click()
        waitFor("Salvar")
        compose.onNode(hasSetTextAction() and hasText("O Alienista")).performTextClearance() // campo Título
        compose.onNodeWithText("Salvar").click()
        waitFor("Informe o título")
        compose.onNode(hasSetTextAction() and hasText("Título")).performTextInput("O Alienista (ed.)") // campo pelo rótulo
        compose.onNodeWithText("Salvar").click()
        waitFor("Informações salvas")
        eventually { compose.onAllNodes(hasContentDescription("O Alienista (ed.)", substring = true)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun favoritar_pelos_detalhes() {
        openLibrary()
        compose.onNodeWithContentDescription("Dom Casmurro, Machado de Assis. 32% ouvido").click()
        waitFor("Capítulos")
        compose.onNodeWithContentDescription("Favorito").assertIsOn().performClick() // toque real (fora de folha)
        waitFor("Removido dos favoritos")
        compose.onNodeWithContentDescription("Favorito").assertIsOff()
    }

    @Test fun descubra_adiciona_a_biblioteca() {
        compose.onNode(hasScrollAction() and hasAnyDescendant(hasText("Olá, Bruno!"))).performScrollToNode(hasText("Quincas Borba"))
        compose.onNodeWithText("Quincas Borba").click()
        waitFor("Adicionar à biblioteca")
        compose.onNodeWithText("Adicionar à biblioteca").click()
        waitFor("“Quincas Borba” está na sua biblioteca")
        val ids = runBlocking { db.bookDao().count() }
        assertEquals(5, ids)
        openLibraryCount("5 livros · Mais recentes")
    }

    private fun openLibraryCount(text: String) {
        compose.onNodeWithText("Biblioteca").click()
        waitFor(text)
    }

    @Test fun recomecar_pede_confirmacao_e_zera() {
        openLibrary()
        compose.onNodeWithContentDescription("Dom Casmurro, Machado de Assis. 32% ouvido").performClick()
        waitFor("Recomeçar")
        compose.onNodeWithText("Recomeçar").performClick()
        waitFor("Recomeçar o livro?")
        compose.onAllNodes(hasText("Recomeçar") and hasClickAction())[1].click() // o do diálogo
        waitFor("Progresso reiniciado")
        waitFor("Ainda não iniciado", substring = true)
        compose.onNodeWithText("Ouvir").assertExists()
    }

    @Test fun detalhes_abertos_pela_inicio_mantem_a_aba_inicio() {
        compose.onNodeWithContentDescription("Ver detalhes de Dom Casmurro").performClick()
        waitFor("Capítulos")
        compose.onNode(hasText("Início") and hasClickAction()).assertIsSelected()
        compose.onNodeWithContentDescription("Voltar").performClick()
        waitFor("Olá, Bruno!")
    }

    @Test fun remover_livro_do_player_esvazia_o_player() {
        compose.onNodeWithText("Continuar").performClick()
        waitFor("não tem texto para ler", substring = true)
        compose.onNodeWithContentDescription("Detalhes do livro").performClick()
        waitFor("Capítulos")
        compose.onNodeWithContentDescription("Mais ações").performClick()
        waitFor("Remover da biblioteca")
        compose.onNodeWithText("Remover da biblioteca").click()
        waitFor("Remover da biblioteca?")
        compose.onNodeWithText("Remover").click()
        waitFor("Nada tocando agora")
    }

    @Test fun continue_ouvindo_vazio() {
        vm.restart("dom-casmurro")
        vm.restart("o-alienista")
        waitFor("Nada em andamento")
        compose.onNodeWithText("Abrir biblioteca").performClick()
        waitFor("4 livros · Mais recentes")
    }

    @Test fun descubra_esvaziado() {
        com.hubwise.books.domain.Discover.all.forEach { vm.addFromDiscover(it) }
        waitFor("Você já adicionou todas as sugestões. Novas obras chegam em breve.")
    }

    @Test fun livro_nao_encontrado() {
        compose.onNodeWithContentDescription("Ver detalhes de Dom Casmurro").performClick()
        waitFor("Capítulos")
        vm.removeBook("dom-casmurro") // removido "por fora" (ex.: outra tela)
        waitFor("Livro não encontrado")
    }

    @Test fun busca_some_ao_trocar_de_aba() {
        openLibrary()
        compose.onNodeWithTag("busca").performTextInput("memorias")
        waitFor("1 livro · Mais recentes")
        compose.onNode(hasText("Perfil") and hasClickAction()).performClick()
        waitFor("Tema escuro")
        compose.onNode(hasText("Biblioteca") and hasClickAction()).performClick()
        waitFor("4 livros · Mais recentes")
    }
}
