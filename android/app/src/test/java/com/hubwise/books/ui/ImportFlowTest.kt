package com.hubwise.books.ui

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.hubwise.books.HubWiseApp
import com.hubwise.books.importer.Samples
import com.hubwise.books.ui.importer.ProcessingScreen
import com.hubwise.books.ui.theme.HubWiseBooksTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.UUID

/**
 * De ponta a ponta com as peças reais do app: arquivo → ImportStarter →
 * WorkManager → ImportWorker → banco → tela Processando.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ImportFlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun eventually(timeoutMs: Long = 20_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (true) {
            compose.waitForIdle()
            if (condition()) return
            if (System.currentTimeMillis() > end) throw AssertionError("condição não atendida em $timeoutMs ms")
            Thread.sleep(50)
        }
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        compose.runOnUiThread {
            val v = compose.activity.window.decorView
            val bmp = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(bmp))
            val out = File(System.getProperty("user.dir"), "build/capturas").apply { mkdirs() }
            File(out, "$name.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun waitFor(text: String) = eventually { compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    @Test fun importar_pdf_depois_duplicata_depois_erro() {
        val app = ApplicationProvider.getApplicationContext<HubWiseApp>()
        WorkManagerTestInitHelper.initializeTestWorkManager(app, Configuration.Builder().setExecutor(SynchronousExecutor()).build())
        val c = app.container
        val vm = AppViewModel(c.prefsRepository, c.bookRepository, importer = c.importStarter)
        val pdf = Samples.pdf()
        fun uriOf(name: String, bytes: ByteArray) = Uri.fromFile(File(app.cacheDir, name).apply { writeBytes(bytes) })

        var workId by mutableStateOf<UUID?>(null)
        var closed = 0
        var opened: String? = null
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            HubWiseBooksTheme {
                workId?.let { id -> ProcessingScreen(vm, id, onClose = { closed++ }, onChooseAnother = {}, onOpenDetails = { opened = it }, onNarration = {}) }
            }
        }

        // 1) sucesso
        workId = runBlocking { c.importStarter.start(uriOf("rua-das-flores.pdf", pdf)) }
        waitFor("Livro importado")
        waitFor("A biblioteca da Rua das Flores")
        compose.onNodeWithText("Capítulos").assertExists()
        compose.onNodeWithText("Pronto para ouvir com a voz Faber, gerada no seu celular.").assertExists()
        compose.onNode(hasText("Ouvir") and hasClickAction()).assertExists() // A4b · H5: importou, já pode ouvir
        shot("21-livro-importado")
        compose.onNodeWithText("Ver detalhes").performSemanticsAction(SemanticsActions.OnClick)
        eventually { opened != null }
        val books = runBlocking { c.bookRepository.books.first() }
        assertEquals(1, books.count { it.sourceHash != null })

        // 2) o mesmo arquivo de novo (com outro nome)
        workId = runBlocking { c.importStarter.start(uriOf("copia.pdf", pdf)) }
        waitFor("Este livro já está na sua biblioteca")
        shot("22-importacao-duplicata")

        // 3) formato não suportado
        workId = runBlocking { c.importStarter.start(uriOf("planilha.xlsx", "PK".toByteArray())) }
        waitFor("Formato não suportado")
        compose.onNodeWithText("Escolher outro arquivo").assertExists()
        shot("23-importacao-erro")
        assertEquals(0, closed)
    }
}
