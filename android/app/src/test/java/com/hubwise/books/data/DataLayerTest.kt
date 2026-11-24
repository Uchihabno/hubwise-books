package com.hubwise.books.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hubwise.books.data.local.AppDatabase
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
