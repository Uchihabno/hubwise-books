package com.hubwise.books.narration

import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.importer.TextStore
import kotlinx.coroutines.flow.first

/**
 * BUG-02 · a divisão em trechos mudou (agora respeita os parágrafos), então o
 * número do trecho salvo apontaria para outro lugar do texto. Uma vez só, converte
 * cada posição salva para o trecho novo que começa no mesmo ponto do texto.
 */
object PositionMigration {
    suspend fun run(prefs: PrefsRepository, books: BookRepository, texts: TextStore) {
        if (prefs.splitV2Done()) return
        for (b in books.books.first()) {
            val pos = b.position
            if (pos.sentence <= 0) continue
            val text = runCatching { texts.chapterText(b.id, pos.chapterIndex) }.getOrNull() ?: continue
            val newIndex = Sentences.remap(Sentences.legacySplit(text), Sentences.split(text), pos.sentence)
            if (newIndex == pos.sentence) continue
            // só se ninguém mexeu na posição enquanto isso (a leitura pode ter começado)
            books.update(b.id) { cur -> if (cur.position == pos) cur.copy(position = pos.copy(sentence = newIndex)) else cur }
        }
        prefs.setSplitV2Done()
    }
}
