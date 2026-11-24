package com.hubwise.books.importer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/*
 * Começo da importação: copia o arquivo escolhido no seletor do Android
 * para a pasta temporária do app (o acesso ao original pode expirar) e
 * agenda o ImportWorker. Devolve o id da tarefa, que a tela Processando
 * acompanha.
 */
class ImportStarter(private val context: Context, private val workManager: WorkManager) {

    /** Mime types aceitos no seletor do sistema. */
    // octet-stream: alguns gerenciadores de arquivo não reconhecem .epub; o app confere o formato depois
    val mimeTypes = arrayOf("application/pdf", "application/epub+zip", "text/plain", "application/octet-stream")

    suspend fun start(uri: Uri): UUID = withContext(Dispatchers.IO) {
        val name = displayName(uri)
        val dir = File(context.cacheDir, "import").apply { mkdirs() }
        val copy = File(dir, UUID.randomUUID().toString())
        context.contentResolver.openInputStream(uri)?.use { input ->
            copy.outputStream().use { out -> input.copyTo(out) }
        } ?: copy.writeBytes(ByteArray(0)) // não abriu: o worker reporta "arquivo sem texto"
        val request = OneTimeWorkRequestBuilder<ImportWorker>()
            .setInputData(workDataOf(ImportWorker.KEY_PATH to copy.absolutePath, ImportWorker.KEY_NAME to name))
            .addTag("import")
            .build()
        workManager.enqueue(request)
        request.id
    }

    fun observe(id: UUID): Flow<WorkInfo?> = workManager.getWorkInfoByIdFlow(id)

    fun cancel(id: UUID) {
        workManager.cancelWorkById(id)
    }

    /** Nome do arquivo como o usuário vê ("Dom Casmurro.epub"). */
    private fun displayName(uri: Uri): String =
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "livro"
}
