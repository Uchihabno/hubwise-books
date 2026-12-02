package com.hubwise.books.importer

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.data.local.AppDatabase
import com.hubwise.books.domain.BookStatus
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Importação completa (sem WorkManager): arquivo → livro na biblioteca + texto guardado. */
@RunWith(RobolectricTestRunner::class)
class ImportProcessorTest {
    @get:Rule val tmp = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: AppDatabase
    private lateinit var repo: BookRepository
    private lateinit var texts: TextStore
    private lateinit var filesDir: File
    private lateinit var processor: ImportProcessor

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        PDFBoxResourceLoader.init(ctx)
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
        val prefs = PrefsRepository(PreferenceDataStoreFactory.create(scope = scope) { File(tmp.root, "p.preferences_pb") })
        filesDir = tmp.newFolder("files")
        texts = TextStore(filesDir)
        repo = BookRepository(db.bookDao(), prefs, texts)
        processor = ImportProcessor(repo, texts, now = { 7L }, minStepMs = 0)
    }

    @After fun tearDown() {
        db.close()
        scope.cancel()
    }

    private fun file(name: String, bytes: ByteArray) = File(tmp.root, name).apply { writeBytes(bytes) }

    @Test fun importa_epub_e_guarda_o_texto() = runBlocking {
        val steps = mutableListOf<Int>()
        val out = processor.process(file("a.epub", Samples.epub()), "A biblioteca.epub") { steps += it }
        assertEquals(listOf(0, 1, 2, 3), steps)
        val id = (out as ImportOutcome.Imported).bookId
        val book = repo.books.first().first { it.id == id }
        assertEquals(BookStatus.READY, book.status) // A4b: nasce pronto para ouvir
        assertEquals(3, book.chapters.size)
        assertEquals(7L, book.importedAt)
        assertTrue(texts.chapterText(id, 1)!!.contains("não havia livros"))
    }

    @Test fun mesmo_arquivo_de_novo_e_duplicata() = runBlocking {
        val bytes = Samples.pdf() // o mesmo arquivo, salvo com outro nome
        val first = processor.process(file("a.pdf", bytes), "livro.pdf") {} as ImportOutcome.Imported
        val again = processor.process(file("b.pdf", bytes), "copia.pdf") {}
        assertEquals(ImportOutcome.Duplicate(first.bookId), again)
        assertEquals(1, repo.books.first().size)
    }

    // MEL-03: livro importado com a divisão antiga; reimportar organiza como no sumário e mantém o progresso
    @Test fun reimportar_epub_organiza_pelo_sumario_sem_perder_o_progresso() = runBlocking {
        val bytes = sumarioEpub()
        val id = (processor.process(file("s.epub", bytes), "s.epub") {} as ImportOutcome.Imported).bookId
        // simula a versão anterior: "Vinte e oito anos depois" separado, sem partes, parado nele
        val oldTexts = listOf(
            RawChapter("Capítulo 1", "dedicado"),
            RawChapter("PRÓLOGO", "Prólogo\n\n" + List(40) { "prologo" }.joinToString(" ")),
            RawChapter("Vinte e oito anos depois", "Vinte e oito anos depois\n\n" + List(40) { "depois" }.joinToString(" ")),
        )
        texts.save(id, oldTexts)
        repo.replaceChapters(id) { b ->
            b.copy(
                chapters = oldTexts.mapIndexed { i, c -> com.hubwise.books.domain.Chapter("$id-c${i + 1}", c.title, 60) },
                position = com.hubwise.books.domain.Position(2, 5, 1),
            )
        }
        assertTrue(texts.saveCover(id, Samples.jpeg())) // capa que o livro já tinha
        val released = mutableListOf<String>()
        val p2 = ImportProcessor(repo, texts, now = { 9L }, minStepMs = 0, releaseBook = { released += it })
        val out = p2.process(file("s2.epub", bytes), "s.epub") {}
        assertEquals(ImportOutcome.Duplicate(id, restructured = true), out)
        assertEquals(listOf(id), released)
        val book = repo.books.first().single { it.id == id }
        assertEquals(listOf("Abertura", "Prólogo", "1", "2", "3", "Epílogo"), book.chapters.map { it.title })
        assertEquals("PRIMEIRA PARTE", book.chapters[2].part)
        assertEquals(1, book.position.chapterIndex) // o texto de "Vinte e oito anos depois" agora está no Prólogo
        val parts = com.hubwise.books.narration.Sentences.split(texts.chapterText(id, 1)!!)
        assertTrue(parts[book.position.sentence].startsWith("depois"))
        assertEquals(7L, book.importedAt) // o resto do livro fica igual
        assertTrue(texts.hasCover(id)) // a troca de pastas não perde a capa
        assertEquals(6, (0..10).count { texts.hasChapter(id, it) }) // só os textos da divisão nova
        // de novo: nada muda
        assertEquals(ImportOutcome.Duplicate(id), p2.process(file("s3.epub", bytes), "s.epub") {})
    }

    @Test fun erro_nao_adiciona_nada() = runBlocking {
        assertEquals(ImportOutcome.Failed(ImportErrorKind.SCANNED), processor.process(file("s.pdf", Samples.pdf(scanned = true)), "s.pdf") {})
        assertEquals(ImportOutcome.Failed(ImportErrorKind.UNSUPPORTED), processor.process(file("x.docx", "abc".toByteArray()), "x.docx") {})
        assertEquals(ImportOutcome.Failed(ImportErrorKind.EMPTY), processor.process(file("v.txt", ByteArray(0)), "v.txt") {})
        assertEquals(0, repo.books.first().size)
    }

    @Test fun remover_livro_apaga_o_texto_guardado() = runBlocking {
        val id = (processor.process(file("c.txt", Samples.txt().toByteArray()), "conto.txt") {} as ImportOutcome.Imported).bookId
        assertTrue(texts.chapterText(id, 0) != null)
        repo.remove(id)
        assertNull(texts.chapterText(id, 0))
    }

    @Test fun duas_importacoes_simultaneas_do_mesmo_arquivo() = runBlocking {
        val bytes = Samples.epub()
        val slow = ImportProcessor(repo, texts, now = { 7L }, minStepMs = 30)
        val results = listOf(
            async(Dispatchers.IO) { slow.process(file("x1.epub", bytes), "x.epub") {} },
            async(Dispatchers.IO) { slow.process(file("x2.epub", bytes), "x.epub") {} },
        ).awaitAll()
        assertEquals(1, results.count { it is ImportOutcome.Imported })
        assertEquals(1, results.count { it is ImportOutcome.Duplicate })
        val id = (results.first { it is ImportOutcome.Imported } as ImportOutcome.Imported).bookId
        assertTrue(texts.chapterText(id, 0) != null) // o texto do livro que ficou continua lá
        assertEquals(1, repo.books.first().size)
    }

    @Test fun cancelar_na_ultima_etapa_nao_adiciona_o_livro() = runBlocking {
        val slow = ImportProcessor(repo, texts, now = { 7L }, minStepMs = 200)
        val job = launch(Dispatchers.IO) {
            slow.process(file("c.epub", Samples.epub()), "c.epub") { step -> if (step == 3) this@launch.cancel() }
        }
        job.join()
        assertEquals(0, repo.books.first().size)
        assertTrue(File(filesDir, "books").listFiles().isNullOrEmpty()) // nenhum texto órfão
    }

    /** Grava os arquivos de exemplo em build/exemplos (para testar no celular). */
    @Test fun gera_arquivos_de_exemplo() {
        val dir = File(System.getProperty("user.dir"), "build/exemplos").apply { mkdirs() }
        File(dir, "a-biblioteca-da-rua-das-flores.epub").writeBytes(Samples.epub())
        File(dir, "a-biblioteca-da-rua-das-flores.pdf").writeBytes(Samples.pdf())
        File(dir, "a-biblioteca-da-rua-das-flores.txt").writeText(Samples.txt())
        File(dir, "exemplo-escaneado.pdf").writeBytes(Samples.pdf(scanned = true))
        assertEquals(4, dir.listFiles()!!.size)
    }
}
