package com.hubwise.books.ui

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.data.local.AppDatabase
import com.hubwise.books.domain.Discover
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import android.os.Looper

/** ViewModel com banco real: toques repetidos e rápidos não corrompem nem fecham o app. */
@RunWith(RobolectricTestRunner::class)
class AppViewModelTest {
    @get:Rule val tmp = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: AppDatabase
    private lateinit var vm: AppViewModel

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
        val prefs = PrefsRepository(PreferenceDataStoreFactory.create(scope = scope) { java.io.File(tmp.root, "p.preferences_pb") })
        vm = AppViewModel(prefs, BookRepository(db.bookDao(), prefs), now = { 1_000L })
        waitUntil { vm.books.value?.size == 4 }
    }

    @After fun tearDown() {
        db.close()
        scope.cancel()
    }

    /** processa a fila principal (onde o ViewModel roda) até a condição valer */
    private fun waitUntil(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!condition()) {
            shadowOf(Looper.getMainLooper()).idle()
            check(System.currentTimeMillis() < end) { "tempo esgotado" }
            Thread.sleep(20)
        }
    }

    private fun book(id: String) = runBlocking { db.bookDao().getBook(id) }

    @Test fun adicionar_duas_vezes_seguidas_nao_fecha_o_app() {
        val q = Discover.all.first()
        vm.addFromDiscover(q)
        vm.addFromDiscover(q)
        waitUntil { vm.books.value?.size == 5 }
        Thread.sleep(200)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(5, runBlocking { db.bookDao().count() })
    }

    @Test fun favoritar_rapido_tres_vezes_e_editar() {
        vm.toggleFavorite("o-alienista")
        vm.toggleFavorite("o-alienista")
        vm.toggleFavorite("o-alienista")
        assertTrue(vm.editBook("o-alienista", "O Alienista (ed.)", "Machado de Assis", com.hubwise.books.domain.Category.FICCAO))
        waitUntil { book("o-alienista")?.book?.title == "O Alienista (ed.)" }
        assertEquals(true, book("o-alienista")?.book?.favorite) // 3 trocas a partir de "não favorito"
    }

    @Test fun ouvir_aponta_o_player_e_marca_ouvido_agora() {
        assertTrue(vm.listen("dom-casmurro"))
        waitUntil { vm.playerBook.value?.id == "dom-casmurro" }
        waitUntil { book("dom-casmurro")?.book?.lastPlayedAt == 1_000L }
        assertEquals(false, vm.listen("memorias-postumas")) // sem narração: não carrega (a tela abre a Narração)
    }

    @Test fun salvar_narracao_sem_texto_mantem_aguardando_e_troca_voz_nao_instalada() {
        // a Santa é premium (não instalada): o livro e o padrão ficam com a Faber
        vm.saveNarration("memorias-postumas", com.hubwise.books.domain.VoiceId.SANTA, 1.5f, asDefault = true)
        waitUntil { book("memorias-postumas")?.book?.speed == 1.5f }
        assertEquals("FABER", book("memorias-postumas")?.book?.voice)
        assertEquals(1.5f, book("memorias-postumas")?.book?.speed)
        assertEquals("NEEDS_NARRATION", book("memorias-postumas")?.book?.status)
        waitUntil { vm.prefs.value?.defaultSpeed == 1.5f }
        val msg = runBlocking { withTimeout(5_000) { vm.messages.first() } }
        assertEquals("Voz Faber e 1.5x salvas.", msg)
        assertEquals(com.hubwise.books.domain.VoiceId.FABER, vm.prefs.value?.defaultVoice)
    }
}
