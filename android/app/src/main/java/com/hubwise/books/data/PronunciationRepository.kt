package com.hubwise.books.data

import com.hubwise.books.data.local.ListeningDao
import com.hubwise.books.data.local.PronunciationDao
import com.hubwise.books.data.local.PronunciationEntity
import com.hubwise.books.domain.PronunciationRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/** A7 · H1 — dicionário de pronúncia (um só para todos os livros: decisão D2). */
class PronunciationRepository(private val dao: PronunciationDao) {
    data class Item(val id: Long, val word: String, val sayAs: String)

    private val collator = java.text.Collator.getInstance(java.util.Locale.forLanguageTag("pt-BR")).apply { strength = java.text.Collator.PRIMARY }

    /** em ordem alfabética do português ("Élendel" junto do E) */
    val items: Flow<List<Item>> = dao.observeAll().map { list ->
        list.map { Item(it.id, it.word, it.sayAs) }.sortedWith { a, b -> collator.compare(a.word, b.word) }
    }
    val rules: Flow<List<PronunciationRule>> = dao.observeAll().map { list -> list.map { PronunciationRule(it.word, it.sayAs) } }

    enum class SaveResult { SAVED, EMPTY, DUPLICATE }

    /** id = null cria; com id, edita. Não deixa a mesma palavra duas vezes (sem diferenciar maiúsculas). */
    suspend fun save(id: Long?, word: String, sayAs: String): SaveResult {
        val w = com.hubwise.books.domain.Pronouncer.normalize(word)
        val s = com.hubwise.books.domain.Pronouncer.normalize(sayAs)
        if (w.isEmpty() || s.isEmpty()) return SaveResult.EMPTY
        val key = w.lowercase()
        val other = dao.findByKey(key)
        if (other != null && other.id != id) return SaveResult.DUPLICATE
        dao.upsert(PronunciationEntity(id = id ?: 0, word = w, wordKey = key, sayAs = s))
        return SaveResult.SAVED
    }

    suspend fun delete(id: Long) = dao.delete(id)
}

/**
 * A7 · H2 — tempo ouvido por dia. A leitura avisa a cada trecho tocado;
 * aqui junta em memória e grava no banco de tempos em tempos (e ao pausar/parar).
 */
class ListeningLog(
    private val dao: ListeningDao,
    private val scope: CoroutineScope,
    private val today: () -> LocalDate = LocalDate::now,
) {
    val days: Flow<Map<LocalDate, Int>> = dao.observeAll().map { list ->
        list.mapNotNull { e -> runCatching { LocalDate.parse(e.day) }.getOrNull()?.let { it to e.seconds } }.toMap()
    }

    private val lock = Mutex()
    private var pendingDay: LocalDate? = null
    private var pendingSec = 0.0

    /** soma segundos que tocaram; grava quando passa de 30 s ou o dia muda */
    fun add(seconds: Double) {
        if (seconds <= 0) return
        scope.launch {
            lock.withLock {
                val d = today()
                if (pendingDay != null && pendingDay != d) writeLocked()
                pendingDay = d
                pendingSec += seconds
                // grava a cada ~10 s: se o Android matar o app, perde no máximo isso
                if (pendingSec >= 10) writeLocked()
            }
        }
    }

    /** grava o que estiver pendente (pausa, parada, fim do livro) */
    fun flush() {
        scope.launch { lock.withLock { writeLocked() } }
    }

    private suspend fun writeLocked() {
        val d = pendingDay ?: return
        val whole = pendingSec.toInt()
        if (whole <= 0) return
        dao.ensureDay(d.toString())
        dao.addTo(d.toString(), whole)
        pendingSec -= whole
    }
}
