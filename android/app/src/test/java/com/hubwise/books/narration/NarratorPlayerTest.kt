package com.hubwise.books.narration

import android.content.Context
import android.os.Looper
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.media3.common.Player
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.data.local.AppDatabase
import com.hubwise.books.domain.Book
import com.hubwise.books.importer.RawChapter
import com.hubwise.books.importer.TextStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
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
import org.robolectric.Shadows.shadowOf

/** A5 · o "Player" que o Android enxerga (notificação, fone): estado e comandos, sem som. */
@RunWith(RobolectricTestRunner::class)
class NarratorPlayerTest {
    @get:Rule val tmp = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: AppDatabase
    private lateinit var repo: BookRepository
    private lateinit var player: NarratorPlayer
    private val book = MutableStateFlow<Book?>(null)

    @Before fun start() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        val prefs = PrefsRepository(PreferenceDataStoreFactory.create(scope = scope) { java.io.File(tmp.root, "p.preferences_pb") })
        val text = TextStore(tmp.newFolder("texto"))
        repo = BookRepository(db.bookDao(), prefs, text)
        runBlocking { repo.seedDemoIfNeeded() }
        text.save("dom-casmurro", List(10) { i -> RawChapter("Cap $i", (1..40).joinToString(" ") { "Frase número $it do capítulo $i." }) })
        val noVoice = object : VoiceSource {
            override fun list(path: String) = emptyList<String>()
            override fun open(path: String) = throw java.io.FileNotFoundException(path)
        }
        val narrator = Narrator(ctx, text, repo, VoiceInstaller(noVoice, tmp.newFolder("voz"), "t", 1))
        player = NarratorPlayer(narrator, book, scope)
    }

    @After fun tearDown() {
        player.release()
        db.close()
        scope.cancel()
    }

    private fun dom() = runBlocking { db.bookDao().getBook("dom-casmurro") }!!

    private fun domBook(): Book = runBlocking { repo.books.first() }.first { it.id == "dom-casmurro" }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun eventually(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 5_000
        while (!condition()) {
            if (System.currentTimeMillis() > end) throw AssertionError("condição não atendida")
            idle(); Thread.sleep(30)
        }
    }

    @Test fun sem_livro_fica_parado_e_sem_comandos() {
        idle()
        assertEquals(Player.STATE_IDLE, player.playbackState)
        assertEquals(0, player.mediaItemCount)
        assertFalse(player.isCommandAvailable(Player.COMMAND_PLAY_PAUSE))
    }

    @Test fun livro_carregado_mas_sem_tocar_nao_gera_notificacao() {
        book.value = domBook()
        eventually { player.mediaItemCount == 10 }
        // IDLE: o Android não mostra notificação de algo que ainda não tocou
        assertEquals(Player.STATE_IDLE, player.playbackState)
        assertFalse(player.playWhenReady)
        assertEquals(3, player.currentMediaItemIndex) // capítulo IV, onde o livro parou
        assertTrue(player.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT))
        assertEquals("Capítulo 4 de 10 · IV · Um dever amaríssimo", player.mediaMetadata.artist.toString())
        assertTrue((player.mediaMetadata.artworkData?.size ?: 0) > 0) // capa na tela de bloqueio
    }

    @Test fun anterior_e_proximo_trocam_de_capitulo_parado() {
        book.value = domBook()
        eventually { player.mediaItemCount == 10 }
        player.seekToPrevious()
        eventually { dom().book.chapterIndex == 2 && dom().book.positionSentence == 0 }
        book.value = domBook()
        eventually { player.currentMediaItemIndex == 2 }
        player.seekToNext()
        eventually { dom().book.chapterIndex == 3 && dom().book.positionSentence == 0 }
    }

    @Test fun avancar_30s_parado_avanca_trechos() {
        book.value = domBook()
        eventually { player.mediaItemCount == 10 }
        player.seekForward()
        eventually { dom().book.chapterIndex == 3 && dom().book.positionSentence > 0 }
    }
}
