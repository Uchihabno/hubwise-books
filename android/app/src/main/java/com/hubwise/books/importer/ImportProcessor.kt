package com.hubwise.books.importer

import com.hubwise.books.data.BookRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.io.File

/** Resultado de uma importação. */
sealed interface ImportOutcome {
    data class Imported(val bookId: String) : ImportOutcome
    data class Duplicate(val bookId: String) : ImportOutcome
    data class Failed(val kind: ImportErrorKind) : ImportOutcome
}

/*
 * As 4 etapas da importação (mesmas do protótipo, PROCESS_STEPS):
 *   0 Lendo o arquivo · 1 Extraindo o texto · 2 Separando os capítulos · 3 Preparando a biblioteca
 * Roda dentro do ImportWorker; separado dele para ser testado sem WorkManager.
 */
class ImportProcessor(
    private val repo: BookRepository,
    private val texts: TextStore,
    private val now: () -> Long = System::currentTimeMillis,
    /** pausa mínima por etapa, para o usuário conseguir acompanhar (0 nos testes) */
    private val minStepMs: Long = 350,
) {
    companion object {
        val STEPS = listOf("Lendo o arquivo", "Extraindo o texto", "Separando os capítulos", "Preparando a biblioteca")

        /** arquivos maiores que isso nem são abertos (protege a memória do celular) */
        const val MAX_BYTES = 150L * 1024 * 1024
    }

    suspend fun process(file: File, fileName: String, onStep: suspend (Int) -> Unit): ImportOutcome {
        var savedTextFor: String? = null
        try {
            // 0 · ler o arquivo e reconhecer duplicata
            onStep(0)
            if (file.length() > MAX_BYTES) return ImportOutcome.Failed(ImportErrorKind.CORRUPTED)
            val bytes = file.readBytes()
            val hash = Importer.sha256(bytes)
            repo.findBySourceHash(hash)?.let { return ImportOutcome.Duplicate(it) }
            pause()

            // 1 · extrair o texto (cada formato tem seu leitor)
            onStep(1)
            val (format, extracted) = try {
                Importer.read(fileName, bytes)
            } catch (e: ImportException) {
                return ImportOutcome.Failed(e.kind)
            } catch (e: OutOfMemoryError) {
                return ImportOutcome.Failed(ImportErrorKind.CORRUPTED)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                return ImportOutcome.Failed(ImportErrorKind.CORRUPTED)
            }
            pause()

            // 2 · capítulos e duração
            onStep(2)
            val book = Importer.toBook(extracted, format, fileName, bytes, hash, now())
            pause()

            // 3 · guardar o texto e pôr o livro na biblioteca
            onStep(3)
            texts.save(book.id, extracted.chapters)
            savedTextFor = book.id
            if (!repo.add(book)) {
                // mesmo id já existe (corrida rara): fica o que já estava
                texts.delete(book.id)
                return ImportOutcome.Duplicate(book.id)
            }
            savedTextFor = null
            pause()
            return ImportOutcome.Imported(book.id)
        } catch (e: CancellationException) {
            // cancelado pelo usuário: não deixa texto órfão para trás
            savedTextFor?.let { texts.delete(it) }
            throw e
        }
    }

    private suspend fun pause() {
        if (minStepMs > 0) delay(minStepMs)
    }
}
