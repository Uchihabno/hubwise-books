package com.hubwise.books.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hubwise.books.data.local.AppDatabase
import com.hubwise.books.domain.Category
import com.hubwise.books.domain.LibraryFilter
import com.hubwise.books.domain.LibrarySort
import com.hubwise.books.domain.LibraryView
import com.hubwise.books.domain.toBook
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Banco (Room) e preferências (DataStore) de verdade, rodando no computador. */
@RunWith(RobolectricTestRunner::class)
class DataLayerTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var db: AppDatabase
    private lateinit var scope: CoroutineScope
    private lateinit var prefs: PrefsRepository
    private lateinit var repo: BookRepository

    private fun newPrefs(file: String = "prefs.preferences_pb") =
        PrefsRepository(PreferenceDataStoreFactory.create(scope = scope) { java.io.File(tmp.root, file) })

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        prefs = newPrefs()
        repo = BookRepository(db.bookDao(), prefs)
    }

    @After fun tearDown() {
        db.close()
        scope.cancel()
    }

    @Test fun primeira_abertura_cria_os_4_livros_de_exemplo_com_capitulos_em_ordem() = runBlocking {
        repo.seedDemoIfNeeded()
        val books = repo.books.first()
        assertEquals(4, books.size)
        // mais recente importado primeiro
        assertEquals("memorias-postumas", books.first().id)
        val dom = books.first { it.id == "dom-casmurro" }
        assertEquals(DemoBooks.all.first { it.id == "dom-casmurro" }, dom)
    }

    @Test fun livros_de_exemplo_nao_sao_criados_duas_vezes() = runBlocking {
        repo.seedDemoIfNeeded()
        repo.seedDemoIfNeeded()
        assertEquals(4, db.bookDao().count())
    }

    @Test fun se_o_usuario_apagar_tudo_os_exemplos_nao_voltam() = runBlocking {
        repo.seedDemoIfNeeded()
        db.clearAllTables()
        repo.seedDemoIfNeeded()
        assertEquals(0, db.bookDao().count())
    }

    @Test fun apagar_livro_apaga_os_capitulos_junto() = runBlocking {
        repo.seedDemoIfNeeded()
        // sem ligar nada na mão: o próprio Room liga as chaves estrangeiras
        db.openHelper.writableDatabase.execSQL("DELETE FROM books WHERE id = 'dom-casmurro'")
        val c = db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM chapters WHERE bookId = 'dom-casmurro'")
        c.moveToFirst()
        assertEquals(0, c.getInt(0))
        c.close()
    }

    @Test fun atualizar_livro_nao_apaga_os_capitulos() = runBlocking {
        repo.seedDemoIfNeeded()
        repo.update("dom-casmurro") { it.copy(favorite = false, title = "Dom Casmurro (editado)") }
        val depois = repo.books.first().first { it.id == "dom-casmurro" }
        assertEquals("Dom Casmurro (editado)", depois.title)
        assertFalse(depois.favorite)
        assertEquals(10, depois.chapters.size)
    }

    @Test fun adicionar_e_remover_livro() = runBlocking {
        repo.seedDemoIfNeeded()
        assertTrue(repo.add(com.hubwise.books.domain.Discover.all.first().toBook(1L)))
        assertFalse(repo.add(com.hubwise.books.domain.Discover.all.first().toBook(2L))) // repetido: ignora, sem erro
        assertEquals(5, repo.books.first().size)
        assertEquals(5, repo.books.first().first { it.id == "quincas-borba" }.chapters.size)
        repo.remove("quincas-borba")
        assertEquals(4, repo.books.first().size)
    }

    @Test fun alteracoes_seguidas_nao_se_apagam() = runBlocking {
        repo.seedDemoIfNeeded()
        // favoritar duas vezes volta ao valor original; editar logo depois não desfaz o favorito
        repo.update("o-alienista") { it.copy(favorite = !it.favorite) }
        repo.update("o-alienista") { it.copy(favorite = !it.favorite) }
        repo.update("o-alienista") { it.copy(favorite = !it.favorite) }
        repo.update("o-alienista") { it.copy(title = "Novo título") }
        val b = repo.books.first().first { it.id == "o-alienista" }
        assertTrue(b.favorite)
        assertEquals("Novo título", b.title)
        assertEquals(null, repo.update("nao-existe") { it })
    }

    @Test fun remover_o_livro_do_player_esvazia_o_player() = runBlocking {
        repo.seedDemoIfNeeded()
        prefs.setPlayerBook("o-alienista")
        repo.remove("dom-casmurro")
        assertEquals("o-alienista", prefs.prefs.first().playerBookId) // outro livro: player continua
        repo.remove("o-alienista")
        assertEquals(null, prefs.prefs.first().playerBookId)
    }

    @Test fun preferencias_da_biblioteca_ficam_salvas() = runBlocking {
        prefs.setLibraryView(LibraryView.LIST)
        prefs.setLibrarySort(LibrarySort.TITLE)
        prefs.setLibraryFilter(LibraryFilter.Of(Category.FICCAO))
        scope.coroutineContext[Job]!!.cancelAndJoin()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val p = newPrefs().prefs.first()
        assertEquals(LibraryView.LIST, p.libraryView)
        assertEquals(LibrarySort.TITLE, p.librarySort)
        assertEquals(LibraryFilter.Of(Category.FICCAO), p.libraryFilter)
    }

    @Test fun preferencias_padrao_escuro_sem_apresentacao_vista() = runBlocking {
        val p = prefs.prefs.first()
        assertEquals(ThemeMode.DARK, p.theme)
        assertFalse(p.onboardingDone)
    }

    @Test fun preferencias_continuam_salvas_ao_reabrir() = runBlocking {
        prefs.setTheme(ThemeMode.LIGHT)
        prefs.setOnboardingDone()
        scope.coroutineContext[Job]!!.cancelAndJoin() // "fecha o app" e espera fechar de verdade
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val reopened = newPrefs()
        val p = reopened.prefs.first()
        assertEquals(ThemeMode.LIGHT, p.theme)
        assertTrue(p.onboardingDone)
    }
}
