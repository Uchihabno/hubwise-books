package com.hubwise.books.importer

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.hubwise.books.HubWiseApp
import java.io.File

/*
 * Tarefa de importação no WorkManager: continua mesmo com o app
 * minimizado. Recebe a cópia do arquivo (feita pelo ImportStarter),
 * publica a etapa atual como "progresso" e devolve o resultado.
 */
class ImportWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_PATH = "path"
        const val KEY_NAME = "name"
        const val KEY_STEP = "step"
        const val KEY_BOOK = "book"
        const val KEY_DUPLICATE = "duplicate"
        const val KEY_ERROR = "error"
    }

    override suspend fun doWork(): Result {
        val path = inputData.getString(KEY_PATH) ?: return Result.failure(workDataOf(KEY_ERROR to ImportErrorKind.CORRUPTED.name))
        val name = inputData.getString(KEY_NAME).orEmpty()
        val file = File(path)
        val processor = (applicationContext as HubWiseApp).container.importProcessor
        var current = 0
        return try {
            val out = processor.process(file, name) { step ->
                current = step
                setProgress(workDataOf(KEY_STEP to step, KEY_NAME to name))
            }
            // o WorkManager descarta o "progresso" ao terminar: nome e etapa vão junto no resultado
            when (out) {
                is ImportOutcome.Imported -> Result.success(workDataOf(KEY_BOOK to out.bookId, KEY_NAME to name, KEY_STEP to current))
                is ImportOutcome.Duplicate -> Result.success(workDataOf(KEY_DUPLICATE to out.bookId, KEY_NAME to name, KEY_STEP to current))
                is ImportOutcome.Failed -> Result.failure(workDataOf(KEY_ERROR to out.kind.name, KEY_NAME to name, KEY_STEP to current))
            }
        } finally {
            file.delete() // a cópia temporária não é mais necessária
        }
    }
}
