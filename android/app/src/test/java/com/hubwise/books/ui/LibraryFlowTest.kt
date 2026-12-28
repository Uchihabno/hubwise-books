package com.hubwise.books.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.Role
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
import androidx.compose.ui.test.performScrollTo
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
        waitFor("Olá!")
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

    private fun chip(label: String) {
        compose.onNodeWithTag("filtros").performScrollToNode(hasText(label))
        compose.onNode(hasText(label) and hasRole(Role.Checkbox)).click()
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    @Test fun chip_favoritos_e_ordenacao_ficam_salvos() {
        openLibrary()
        chip("Favoritos")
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
        compose.onNodeWithContentDescription("Dom Casmurro, Machado de Assis. Lendo. 32% ouvido").click()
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
        compose.onNodeWithContentDescription("Dom Casmurro, Machado de Assis. Lendo. 32% ouvido").click()
        waitFor("Capítulos")
        compose.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("VI · Tio Cosme", substring = true))
        compose.onNodeWithContentDescription("VI · Tio Cosme", substring = true).click()
        waitFor("Ouvir a partir deste capítulo?")
        compose.onNodeWithText("Ouvir daqui").click()
        waitFor("não tem texto para ler", substring = true)
        waitFor("VI · Tio Cosme", substring = true)
    }

    // UX 2.0 · D2: a tela Narração saiu; livro de exemplo sem texto explica num aviso
    @Test fun livro_sem_narracao_explica_num_aviso() {
        openLibrary()
        moreActions("Memórias Póstumas de Brás Cubas")
        waitFor("Trocar capa")
        compose.onNodeWithText("Configurar narração").assertDoesNotExist()
        compose.onNodeWithText("Ver detalhes").click()
        waitFor("Como ouvir este livro")
        compose.onNodeWithText("Como ouvir este livro").performClick()
        waitFor("não tem o texto da obra", substring = true)
    }

    private fun openDefaultNarration() {
        compose.onNode(hasText("Perfil") and hasClickAction()).performClick()
        waitFor("Voz e velocidade padrão")
        compose.onNodeWithText("Voz e velocidade padrão").performSemanticsAction(SemanticsActions.OnClick)
        waitFor("Velocidade padrão")
    }

    @Test fun padrao_do_perfil_salva_voz_e_velocidade() {
        openDefaultNarration()
        // a Santa aparece como premium, mas não pode ser escolhida
        compose.onNodeWithText("Premium · em breve").assertExists()
        compose.onNode(hasText("Santa") and hasClickAction()).assertIsNotEnabled()
        compose.onNode(hasText("Faber") and hasClickAction()).click()
        compose.onNodeWithContentDescription("Aumentar velocidade padrão").click()
        // beta6: depois do 1,0x vem o 1,1x
        eventually { runBlocking { prefs.prefs.first() }.let { it.defaultVoice == VoiceId.FABER && it.defaultSpeed == 1.1f } }
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitFor("Faber · 1.1x nos próximos livros")
    }

    @Test fun perfil_toques_rapidos_nao_se_desfazem() {
        openDefaultNarration()
        compose.onNode(hasText("Faber") and hasClickAction()).click()
        compose.onNodeWithContentDescription("Aumentar velocidade padrão").click()
        compose.onNodeWithContentDescription("Aumentar velocidade padrão").click()
        eventually { runBlocking { prefs.prefs.first() }.let { it.defaultVoice == VoiceId.FABER && it.defaultSpeed == 1.25f } }
    }

    @Test fun pulo_de_voltar_e_avancar_padrao_10_e_escolhido_no_perfil() {
        assertEquals(10, runBlocking { prefs.prefs.first() }.skipSec)
        openDefaultNarration()
        compose.onNodeWithContentDescription("Pular 5 segundos").performScrollTo().click()
        eventually { runBlocking { prefs.prefs.first() }.skipSec == 5 }
        compose.onNodeWithContentDescription("Pular 30 segundos").performScrollTo().click()
        eventually { runBlocking { prefs.prefs.first() }.skipSec == 30 }
        // valor fora da lista é ignorado
        runBlocking { prefs.setSkipSec(7) }
        assertEquals(30, runBlocking { prefs.prefs.first() }.skipSec)
    }

    @Test fun livro_do_descubra_nasce_com_o_padrao() {
        // a Santa (premium, não instalada) como padrão gravado vira a Faber
        runBlocking { prefs.setDefaultNarration(VoiceId.SANTA, 1.75f) }
        vm.addFromDiscover(com.hubwise.books.domain.Discover.all.first())
        eventually { runBlocking { db.bookDao().getBook("quincas-borba") }?.book?.let { it.voice == "FABER" && it.speed == 1.75f } == true }
    }

    @Test fun velocidade_tem_limites() {
        openDefaultNarration()
        // beta6: 1,0 → 0,9 → 0,8 → 0,75
        repeat(3) { compose.onNodeWithContentDescription("Diminuir velocidade padrão").click() }
        eventually { runBlocking { prefs.prefs.first() }.defaultSpeed == 0.75f }
        compose.onNodeWithContentDescription("Diminuir velocidade padrão").assertIsNotEnabled() // no limite, desativado
        repeat(8) { compose.onNodeWithContentDescription("Aumentar velocidade padrão").click() }
        eventually { runBlocking { prefs.prefs.first() }.defaultSpeed == 2.0f }
        compose.onNodeWithContentDescription("Aumentar velocidade padrão").assertIsNotEnabled()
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
        compose.onNodeWithContentDescription("Dom Casmurro, Machado de Assis. Lendo. 32% ouvido").click()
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
        compose.onNodeWithContentDescription("Dom Casmurro, Machado de Assis. Lendo. 32% ouvido").click()
        waitFor("Capítulos")
        compose.onNodeWithContentDescription("Favorito").assertIsOn().performClick() // toque real (fora de folha)
        waitFor("Removido dos favoritos")
        compose.onNodeWithContentDescription("Favorito").assertIsOff()
    }

    // Descubra escondido até ter o catálogo com o texto das obras (MEL-04); adicionar continua funcionando por dentro
    @Test fun descubra_escondido() {
        compose.onNode(hasScrollAction() and hasAnyDescendant(hasText("Olá!"))).performScrollToNode(hasText("Minha biblioteca"))
        compose.onNodeWithText("Descubra").assertDoesNotExist()
        compose.onNodeWithText("Quincas Borba").assertDoesNotExist()
    }

    private fun openLibraryCount(text: String) {
        compose.onNodeWithText("Biblioteca").click()
        waitFor(text)
    }

    @Test fun recomecar_pede_confirmacao_e_zera() {
        openLibrary()
        compose.onNodeWithContentDescription("Dom Casmurro, Machado de Assis. Lendo. 32% ouvido").performClick()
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
        waitFor("Olá!")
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

    // MEL-01 · Quero ler / Na fila pelo menu ⋮ e filtros por status (a ordem da fila está em ReadingStatusTest)
    @Test fun fila_e_quero_ler_pelo_menu() {
        val title = "Memórias Póstumas de Brás Cubas"
        openLibrary()
        chip("Na fila")
        waitFor("A fila está vazia")
        compose.onNodeWithText("Ver todos").click()
        waitFor("4 livros · Mais recentes")

        moreActions(title)
        waitFor("Adicionar à fila")
        compose.onNodeWithText("Adicionar à fila").click()
        waitFor("“$title” entrou na fila")
        settle()
        chip("Na fila")
        waitFor("1 livro · na ordem da fila")
        compose.onNodeWithContentDescription("$title, Machado de Assis. Na fila, 1º", substring = true).assertExists()

        // único da fila: nem sobe nem desce; MEL-05: não existe mais "Quero ler"
        moreActions(title)
        waitFor("Tirar da fila")
        compose.onNodeWithText("Subir na fila").assertDoesNotExist()
        compose.onNodeWithText("Descer na fila").assertDoesNotExist()
        compose.onNode(hasText("Quero ler")).assertDoesNotExist()
        compose.onNodeWithText("Tirar da fila").click()
        settle()
        waitFor("A fila está vazia")
        // começados entram sozinhos em Lendo; terminados, em Lidos
        chip("Lendo")
        waitFor("2 livros · Mais recentes")
        chip("Lidos")
        waitFor("1 livro · Mais recentes")
    }

    @Test fun livro_comecado_nao_tem_opcoes_de_fila() {
        openLibrary()
        moreActions("Dom Casmurro")
        waitFor("Editar informações")
        compose.onNodeWithText("Adicionar à fila").assertDoesNotExist()
        compose.onNodeWithText("Tirar de Quero ler").assertDoesNotExist()
        compose.onNodeWithText("Tirar da fila").assertDoesNotExist()
        compose.onNode(hasText("Quero ler") and hasRole(Role.Button)).assertDoesNotExist()
    }
}
