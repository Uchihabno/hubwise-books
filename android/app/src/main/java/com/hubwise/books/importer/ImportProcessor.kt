package com.hubwise.books.importer

import com.hubwise.books.data.BookRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** Resultado de uma importação. */
sealed interface ImportOutcome {
    data class Imported(val bookId: String) : ImportOutcome
    /** coverUpdated: o livro já existia sem capa real e ganhou a do arquivo (UX 2.0) */
    /** restructured (MEL-03): os capítulos foram reorganizados como no sumário do livro, com o progresso mantido */
    data class Duplicate(
        val bookId: String,
        val coverUpdated: Boolean = false,
        val textRestored: Boolean = false,
        val restructured: Boolean = false,
    ) : ImportOutcome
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
    /** MEL-03: antes de trocar os capítulos, o narrador larga este livro (e termina de salvar) */
    private val releaseBook: suspend (String) -> Unit = {},
    private val unblockBook: (String) -> Unit = {},
) {
    companion object {
        val STEPS = listOf("Lendo o arquivo", "Extraindo o texto", "Separando os capítulos", "Preparando a biblioteca")
    }

    /**
     * Uma importação por vez: duas do mesmo arquivo ao mesmo tempo (Início e
     * Biblioteca, ou dois toques) não disputam a mesma pasta de texto; a
     * segunda vê a primeira pronta e vira "já está na biblioteca".
     */
    private val oneAtATime = Mutex()

    suspend fun process(file: File, fileName: String, onStep: suspend (Int) -> Unit): ImportOutcome = oneAtATime.withLock {
        // 0 · ler o arquivo e reconhecer duplicata
        onStep(0)
        if (!file.exists() || file.length() == 0L) return@withLock ImportOutcome.Failed(ImportErrorKind.EMPTY)
        if (file.length() > Importer.MAX_BYTES) return@withLock ImportOutcome.Failed(ImportErrorKind.TOO_LARGE)
        val hash = Importer.sha256(file)
        repo.findBySourceHash(hash)?.let { id ->
            // A8: livro que veio do backup (celular novo) tem progresso mas não tem o texto:
            // reimportar o mesmo arquivo devolve o texto e a capa, sem mexer no progresso.
            // MEL-03: e se a divisão de capítulos mudou (sumário do livro), ela é refeita mantendo o progresso
            val missingText = !texts.hasChapter(id, 0)
            val old = repo.get(id)
            if (missingText || old?.format == com.hubwise.books.domain.BookFormat.EPUB) {
                onStep(1)
                val extracted = try {
                    Importer.read(fileName, file).second
                } catch (e: ImportException) {
                    if (missingText) return@withLock ImportOutcome.Failed(e.kind)
                    null // o livro já tem texto: segue como antes (só a capa, se faltar)
                } catch (e: OutOfMemoryError) {
                    if (missingText) return@withLock ImportOutcome.Failed(ImportErrorKind.TOO_LARGE)
                    null
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    if (missingText) return@withLock ImportOutcome.Failed(ImportErrorKind.CORRUPTED)
                    null
                }
                val restructure = extracted != null && old != null && extracted.chapters.isNotEmpty() &&
                    Restructure.changed(old.chapters, extracted.chapters)
                if (restructure) {
                    val done = withContext(NonCancellable) { restructure(id, extracted!!, file, hash, missingText) }
                    if (done != null) return@withLock done
                }
                if (missingText && extracted != null && extracted.chapters.isNotEmpty()) {
                    texts.save(id, extracted.chapters)
                    extracted.cover?.let { texts.saveCover(id, it) }
                    com.hubwise.books.ui.components.Covers.changed()
                    return@withLock ImportOutcome.Duplicate(id, textRestored = true)
                }
            }
            // UX 2.0: livro importado antes das capas reais → reimportar só atualiza a capa (o progresso fica)
            if (!texts.hasCover(id)) {
                onStep(1)
                val cover = Importer.coverOnly(fileName, file)
                if (cover != null && texts.saveCover(id, cover)) {
                    com.hubwise.books.ui.components.Covers.changed()
                    return@withLock ImportOutcome.Duplicate(id, coverUpdated = true)
                }
            }
            return@withLock ImportOutcome.Duplicate(id)
        }
        pause()

        // 1 · extrair o texto (cada formato tem seu leitor)
        onStep(1)
        val (format, extracted) = try {
            Importer.read(fileName, file)
        } catch (e: ImportException) {
            return@withLock ImportOutcome.Failed(e.kind)
        } catch (e: OutOfMemoryError) {
            return@withLock ImportOutcome.Failed(ImportErrorKind.TOO_LARGE)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            return@withLock ImportOutcome.Failed(ImportErrorKind.CORRUPTED)
        }
        pause()

        // 2 · capítulos e duração
        onStep(2)
        // o livro novo já nasce com a voz e a velocidade padrão (a tela Narração abre com elas)
        val (voice, speed) = repo.narrationDefaults()
        val book = Importer.toBook(extracted, format, fileName, file.length(), hash, now(), voice, speed)
        pause()

        // 3 · guardar o texto e pôr o livro na biblioteca
        onStep(3)
        pause() // a pausa vem ANTES: depois de entrar na biblioteca, não há mais o que cancelar
        currentCoroutineContext().ensureActive()
        // a partir daqui vai até o fim, mesmo que o cancelamento chegue no meio
        withContext(NonCancellable) {
            texts.save(book.id, extracted.chapters)
            extracted.cover?.let { texts.saveCover(book.id, it) }
            if (repo.add(book)) {
                ImportOutcome.Imported(book.id)
            } else {
                // o mesmo id já existe: a pasta de texto é dele, então não apagamos
                ImportOutcome.Duplicate(book.id)
            }
        }
    }

    /**
     * MEL-03: troca os capítulos pelos do sumário mantendo o ponto onde o usuário parou.
     * O narrador larga o livro antes (e não grava mais posição nele) até a troca terminar;
     * o texto novo é preparado ao lado e só entra no lugar depois de o banco aceitar.
     */
    private suspend fun restructure(id: String, extracted: ExtractedBook, file: File, hash: String, missingText: Boolean): ImportOutcome? {
        releaseBook(id)
        try {
            val current = repo.get(id) ?: return null
            // texto do capítulo onde parou, na divisão antiga (null se veio do backup sem texto)
            val oldText = if (missingText) null else texts.chapterText(id, current.position.chapterIndex)
            texts.stage(id, extracted.chapters)
            val updated = repo.replaceChapters(id) { b ->
                val fresh = Importer.toBook(extracted, BookFileFormat.valueOf(b.format.name), b.fileName, file.length(), hash, b.importedAt)
                val chapters = fresh.chapters.mapIndexed { i, c -> c.copy(id = "${b.id}-c${i + 1}") }
                val pos = Restructure.position(b.position, b.chapters, oldText, extracted.chapters, chapters)
                b.copy(chapters = chapters, position = pos)
            }
            if (updated == null) {
                texts.discardStaged(id)
                return null
            }
            texts.commitStaged(id)
            extracted.cover?.let { texts.saveCover(id, it) }
            com.hubwise.books.ui.components.Covers.changed()
            return ImportOutcome.Duplicate(id, textRestored = missingText, restructured = true)
        } finally {
            unblockBook(id)
        }
    }

    private suspend fun pause() {
        if (minStepMs > 0) delay(minStepMs)
    }
}
