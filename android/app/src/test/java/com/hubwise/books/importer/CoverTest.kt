package com.hubwise.books.importer

import android.content.Context
import android.graphics.BitmapFactory
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.data.local.AppDatabase
import com.hubwise.books.domain.Position
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** UX 2.0 · D4 — capa real: tirada do EPUB, guardada reduzida, e reimportar atualiza sem perder o progresso. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CoverTest {
    @get:Rule val tmp = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: AppDatabase
    private lateinit var repo: BookRepository
    private lateinit var texts: TextStore
    private lateinit var processor: ImportProcessor

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
        val prefs = PrefsRepository(PreferenceDataStoreFactory.create(scope = scope) { File(tmp.root, "p.preferences_pb") })
        texts = TextStore(tmp.newFolder("files"))
        repo = BookRepository(db.bookDao(), prefs, texts)
        processor = ImportProcessor(repo, texts, now = { 7L }, minStepMs = 0)
    }

    @After fun tearDown() {
        db.close()
        scope.cancel()
    }

    @Test fun epub_acha_a_capa_dos_quatro_jeitos() {
        val img = Samples.jpeg()
        listOf("property", "meta", "guide", "name").forEach { how ->
            val cover = EpubReader.read(Samples.epub(cover = how, coverImage = img)).cover
            assertArrayEquals("capa por $how", img, cover)
        }
    }

    @Test fun epub_sem_capa_fica_com_a_gerada() {
        assertNull(EpubReader.read(Samples.epub()).cover)
    }

    @Test fun capa_e_guardada_reduzida() {
        assertTrue(texts.saveCover("x", Samples.jpeg(1200, 1800)))
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(texts.coverFile("x").absolutePath, bounds)
        assertEquals(900, bounds.outHeight)
        assertEquals(600, bounds.outWidth)
        // pequena continua do tamanho dela
        assertTrue(texts.saveCover("y", Samples.jpeg(200, 300)))
        BitmapFactory.decodeFile(texts.coverFile("y").absolutePath, bounds)
        assertEquals(300, bounds.outHeight)
    }

    @Test fun imagem_quebrada_nao_vira_capa() {
        assertFalse(texts.saveCover("x", "não é imagem".toByteArray()))
        assertFalse(texts.hasCover("x"))
    }

    private fun file(name: String, bytes: ByteArray) = File(tmp.root, name).apply { writeBytes(bytes) }

    @Test fun importar_guarda_a_capa_e_reimportar_atualiza_sem_perder_o_progresso() = runBlocking {
        val bytes = Samples.epub(cover = "property")
        val first = processor.process(file("a.epub", bytes), "a.epub") {} as ImportOutcome.Imported
        assertTrue(texts.hasCover(first.bookId))

        // livro importado antes das capas reais: sem cover.jpg, e já com progresso
        texts.coverFile(first.bookId).delete()
        repo.update(first.bookId) { it.copy(position = Position(1, 30, 5)) }

        val again = processor.process(file("b.epub", bytes), "a.epub") {}
        assertEquals(ImportOutcome.Duplicate(first.bookId, coverUpdated = true), again)
        assertTrue(texts.hasCover(first.bookId))
        assertEquals(Position(1, 30, 5), repo.update(first.bookId) { it }?.position)

        // com capa: reimportar é só duplicata (não troca a capa que o usuário pode ter escolhido)
        val third = processor.process(file("c.epub", bytes), "a.epub") {}
        assertEquals(ImportOutcome.Duplicate(first.bookId, coverUpdated = false), third)
    }

    // A8: celular novo restaurado do backup — o livro tem progresso mas não tem texto
    @Test fun reimportar_devolve_o_texto_de_livro_restaurado_do_backup() = runBlocking {
        val bytes = Samples.epub(cover = "property")
        val first = processor.process(file("a.epub", bytes), "a.epub") {} as ImportOutcome.Imported
        repo.update(first.bookId) { it.copy(position = Position(1, 30, 5)) }
        texts.delete(first.bookId) // o backup não leva textos nem capa
        assertFalse(texts.hasChapter(first.bookId, 0))

        val again = processor.process(file("b.epub", bytes), "a.epub") {}
        assertEquals(ImportOutcome.Duplicate(first.bookId, textRestored = true), again)
        assertTrue(texts.hasChapter(first.bookId, 0))
        assertTrue(texts.hasCover(first.bookId))
        assertEquals(Position(1, 30, 5), repo.update(first.bookId) { it }?.position)
    }
}
