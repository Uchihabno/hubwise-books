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
import java.io.IOException
import java.util.UUID

/*
 * Começo da importação: confere nome e tamanho, copia o arquivo escolhido
 * no seletor do Android para a pasta temporária do app (o acesso ao
 * original pode expirar) e agenda o ImportWorker. Devolve o id da tarefa,
 * que a tela Processando acompanha.
 *
 * Arquivo de formato errado ou grande demais nem é copiado: a tarefa já
 * nasce com o erro, e a tela Processando mostra a mensagem de sempre.
 */
class ImportStarter(private val context: Context, private val workManager: WorkManager) {

    /** Mime types aceitos no seletor do sistema. */
    // octet-stream: alguns gerenciadores de arquivo não reconhecem .epub; o app confere o formato depois
    val mimeTypes = arrayOf("application/pdf", "application/epub+zip", "text/plain", "application/octet-stream")

    private val dir get() = importDir(context.cacheDir)

    companion object {
        fun importDir(cacheDir: File) = File(cacheDir, "import")

        /**
         * Apaga cópias temporárias esquecidas (ex.: importação cancelada antes
         * de começar). Nenhuma importação dura 2 horas, então é seguro.
         */
        fun cleanupStale(cacheDir: File, now: Long = System.currentTimeMillis()) {
            importDir(cacheDir).listFiles()?.filter { now - it.lastModified() > 2 * 60 * 60 * 1000 }?.forEach { it.delete() }
        }
    }

    /**
     * Lança IOException se o celular não liberar a leitura do arquivo
     * (ex.: arquivo só na nuvem). Quem chama mostra o aviso.
     */
    suspend fun start(uri: Uri): UUID = withContext(Dispatchers.IO) {
        val (name, size) = nameAndSize(uri)
        val ext = name.substringAfterLast('.', "").lowercase()
        val precheck = when {
            ext.isNotEmpty() && ext !in setOf("pdf", "epub", "txt", "text") -> ImportErrorKind.UNSUPPORTED
            size != null && size > Importer.MAX_BYTES -> ImportErrorKind.TOO_LARGE
            else -> null
        }
        if (precheck != null) return@withContext enqueue(workDataOf(ImportWorker.KEY_NAME to name, ImportWorker.KEY_PRECHECK to precheck.name))

        dir.mkdirs()
        val copy = File(dir, UUID.randomUUID().toString())
        try {
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("sem acesso ao arquivo")
            input.use {
                copy.outputStream().use { out ->
                    // cópia com teto: se o tamanho não era conhecido, para logo após o limite
                    val buf = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > Importer.MAX_BYTES) break
                        out.write(buf, 0, n)
                    }
                    if (total > Importer.MAX_BYTES) {
                        copy.delete()
                        return@withContext enqueue(workDataOf(ImportWorker.KEY_NAME to name, ImportWorker.KEY_PRECHECK to ImportErrorKind.TOO_LARGE.name))
                    }
                }
            }
        } catch (e: Exception) {
            copy.delete() // não deixa cópia pela metade
            throw if (e is IOException) e else IOException(e)
        }
        enqueue(workDataOf(ImportWorker.KEY_PATH to copy.absolutePath, ImportWorker.KEY_NAME to name))
    }

    private fun enqueue(data: androidx.work.Data): UUID {
        val request = OneTimeWorkRequestBuilder<ImportWorker>().setInputData(data).addTag("import").build()
        workManager.enqueue(request)
        return request.id
    }

    fun observe(id: UUID): Flow<WorkInfo?> = workManager.getWorkInfoByIdFlow(id)

    fun cancel(id: UUID) {
        workManager.cancelWorkById(id)
    }

    /** Nome como o usuário vê ("Dom Casmurro.epub") e tamanho, se o celular informar. */
    private fun nameAndSize(uri: Uri): Pair<String, Long?> {
        val fromProvider = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (!c.moveToFirst()) {
                    null
                } else {
                    val name = c.getString(0)
                    val size = if (c.isNull(1)) null else c.getLong(1)
                    name to size
                }
            }
        }.getOrNull()
        val name = fromProvider?.first ?: uri.lastPathSegment?.substringAfterLast('/') ?: "livro"
        val size = fromProvider?.second ?: if (uri.scheme == "file") uri.path?.let { File(it).length() } else null
        return name to size
    }
}
