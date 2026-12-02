package com.hubwise.books.importer

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.hubwise.books.HubWiseApp
import kotlinx.coroutines.CancellationException
import java.io.File

/*
 * Tarefa de importação no WorkManager: continua mesmo com o app
 * minimizado. Recebe a cópia do arquivo (feita pelo ImportStarter),
 * publica a etapa atual como "progresso" e devolve o resultado.
 * O WorkManager descarta o "progresso" ao terminar: nome e etapa vão
 * junto no resultado.
 */
class ImportWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_PATH = "path"
        const val KEY_NAME = "name"
        const val KEY_STEP = "step"
        const val KEY_BOOK = "book"
        const val KEY_DUPLICATE = "duplicate"
        const val KEY_COVER_UPDATED = "cover_updated"
        const val KEY_TEXT_RESTORED = "text_restored"
        const val KEY_RESTRUCTURED = "restructured"
        const val KEY_ERROR = "error"

        /** erro já descoberto antes de copiar (formato ou tamanho) */
        const val KEY_PRECHECK = "precheck"
    }

    override suspend fun doWork(): Result {
        val name = inputData.getString(KEY_NAME).orEmpty()
        inputData.getString(KEY_PRECHECK)?.let { kind ->
            return Result.failure(workDataOf(KEY_ERROR to kind, KEY_NAME to name, KEY_STEP to 0))
        }
        val path = inputData.getString(KEY_PATH)
            ?: return Result.failure(workDataOf(KEY_ERROR to ImportErrorKind.CORRUPTED.name, KEY_NAME to name, KEY_STEP to 0))
        val file = File(path)
        val processor = (applicationContext as HubWiseApp).container.importProcessor
        var current = 0
        return try {
            val out = processor.process(file, name) { step ->
                current = step
                setProgress(workDataOf(KEY_STEP to step, KEY_NAME to name))
            }
            when (out) {
                is ImportOutcome.Imported -> Result.success(workDataOf(KEY_BOOK to out.bookId, KEY_NAME to name, KEY_STEP to current))
                is ImportOutcome.Duplicate -> Result.success(
                    workDataOf(KEY_DUPLICATE to out.bookId, KEY_COVER_UPDATED to out.coverUpdated, KEY_TEXT_RESTORED to out.textRestored, KEY_RESTRUCTURED to out.restructured, KEY_NAME to name, KEY_STEP to current),
                )
                is ImportOutcome.Failed -> Result.failure(workDataOf(KEY_ERROR to out.kind.name, KEY_NAME to name, KEY_STEP to current))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // erro inesperado (disco cheio, banco): mostra na etapa em que aconteceu
            Result.failure(workDataOf(KEY_ERROR to ImportErrorKind.CORRUPTED.name, KEY_NAME to name, KEY_STEP to current))
        } finally {
            file.delete() // a cópia temporária não é mais necessária
        }
    }
}
