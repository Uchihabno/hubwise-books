package com.hubwise.books.domain

import com.hubwise.books.data.DemoBooks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Regras da Biblioteca e das ações (selectors.ts / reducer.ts do protótipo). */
class LibraryRulesTest {
    private val books = DemoBooks.all
    private fun b(id: String) = books.first { it.id == id }

    @Test fun busca_sem_acento_e_sem_maiusculas() {
        assertEquals("memorias postumas", normalize("  Memórias PÓSTUMAS "))
        assertEquals(listOf("memorias-postumas"), filterBooks(books, "memorias", LibraryFilter.All).map { it.id })
        assertEquals(3, filterBooks(books, "machado", LibraryFilter.All).size) // busca também no autor
        assertEquals(0, filterBooks(books, "tolkien", LibraryFilter.All).size)
    }

    @Test fun filtros_favoritos_e_categoria() {
        assertEquals(setOf("dom-casmurro", "a-metamorfose"), filterBooks(books, "", LibraryFilter.Favorites).map { it.id }.toSet())
        assertEquals(setOf("o-alienista", "a-metamorfose"), filterBooks(books, "", LibraryFilter.Of(Category.FICCAO)).map { it.id }.toSet())
    }

    @Test fun chips_so_das_categorias_presentes() {
        val chips = filterChips(books)
        val status = listOf(ReadingStatus.READING, ReadingStatus.QUEUED, ReadingStatus.READ).map { LibraryFilter.Status(it) }
        assertEquals(listOf(LibraryFilter.All) + status + listOf(LibraryFilter.Favorites, LibraryFilter.Of(Category.LITERATURA), LibraryFilter.Of(Category.FICCAO)), chips)
    }

    @Test fun filtro_salvo_sem_chip_vale_como_todos() {
        assertEquals(LibraryFilter.All, activeFilter(LibraryFilter.Of(Category.NEGOCIOS), books))
        assertEquals(LibraryFilter.Favorites, activeFilter(LibraryFilter.Favorites, books))
    }

    @Test fun filtro_vai_e_volta_das_preferencias() {
        listOf(LibraryFilter.All, LibraryFilter.Favorites, LibraryFilter.Of(Category.FICCAO), LibraryFilter.Status(ReadingStatus.QUEUED)).forEach {
            assertEquals(it, LibraryFilter.fromKey(it.key))
        }
        assertEquals(LibraryFilter.All, LibraryFilter.fromKey("lixo"))
        assertEquals(LibraryFilter.All, LibraryFilter.fromKey(null))
    }

    @Test fun ordenacao_titulo_com_acento_em_ordem_alfabetica() {
        assertEquals(
            listOf("A Metamorfose", "Dom Casmurro", "Memórias Póstumas de Brás Cubas", "O Alienista"),
            sortBooks(books, LibrarySort.TITLE).map { it.title },
        )
    }

    @Test fun ordenacao_progresso_em_andamento_depois_nao_iniciados_depois_concluidos() {
        // Dom 32%, Alienista 12% (em andamento) → Memórias (não iniciado) → Metamorfose (concluído)
        assertEquals(
            listOf("dom-casmurro", "o-alienista", "memorias-postumas", "a-metamorfose"),
            sortBooks(books, LibrarySort.PROGRESS).map { it.id },
        )
    }

    @Test fun ordenacao_recentes_usa_ouvido_ou_importado() {
        // Dom ouvido 22/11 22:10 > Memórias importado 22/11 17:48 > Alienista ouvido 19/11 > Metamorfose ouvido 05/11
        assertEquals(
            listOf("dom-casmurro", "memorias-postumas", "o-alienista", "a-metamorfose"),
            sortBooks(books, LibrarySort.RECENT).map { it.id },
        )
    }

    @Test fun estado_dos_capitulos() {
        val dom = b("dom-casmurro") // no capítulo IV (índice 3)
        assertEquals(ChapterState.DONE, dom.chapterState(2))
        assertEquals(ChapterState.CURRENT, dom.chapterState(3))
        assertEquals(ChapterState.TODO, dom.chapterState(4))
        assertTrue(b("a-metamorfose").chapters.indices.all { b("a-metamorfose").chapterState(it) == ChapterState.DONE })
        assertEquals(ChapterState.TODO, b("memorias-postumas").chapterState(0)) // nunca começado: nada destacado
    }

    @Test fun rotulo_da_acao_principal() {
        assertEquals("Continuar", b("dom-casmurro").mainActionLabel)
        assertEquals("Ouvir de novo", b("a-metamorfose").mainActionLabel)
        assertEquals("Como ouvir este livro", b("memorias-postumas").mainActionLabel)
        assertEquals("Ouvir", b("o-alienista").copy(position = Position(0, 0)).mainActionLabel)
    }

    @Test fun toque_no_capitulo() {
        val dom = b("dom-casmurro")
        assertEquals(ChapterTap.RESUME, dom.chapterTap(3)) // capítulo atual: retoma
        assertEquals(ChapterTap.ASK_CONFIRM, dom.chapterTap(5)) // outro capítulo de livro começado: pergunta
        assertEquals(ChapterTap.START_HERE, dom.copy(position = Position(0, 0)).chapterTap(5)) // livro novo: começa dali
        assertEquals(ChapterTap.ASK_CONFIRM, b("a-metamorfose").chapterTap(2)) // concluído: pergunta
    }

    @Test fun carregar_para_ouvir() {
        val agora = 1_000L
        val dom = b("dom-casmurro").loadedForListening(agora)
        assertEquals(Position(3, 150), dom.position) // continua de onde parou
        assertEquals(agora, dom.lastPlayedAt)
        val cap = b("dom-casmurro").loadedForListening(agora, chapterIndex = 6)
        assertEquals(Position(6, 0), cap.position) // capítulo escolhido começa do início dele
        val meta = b("a-metamorfose").loadedForListening(agora)
        assertFalse(meta.completed) // concluído recomeça
        assertEquals(Position(0, 0), meta.position)
        assertEquals(Position(3, 150), b("dom-casmurro").loadedForListening(agora, chapterIndex = 99).position) // índice inválido ignora
    }

    @Test fun recomecar() {
        val r = b("dom-casmurro").restarted()
        assertEquals(Position(0, 0), r.position)
        assertFalse(r.isStarted)
    }

    @Test fun velocidade_e_tempo_restante() {
        assertEquals("1.25x", formatSpeed(1.25f))
        assertEquals("1.0x", formatSpeed(1f))
        assertEquals("0.75x", formatSpeed(0.75f))
        assertEquals("2.0x", formatSpeed(2f))
        assertEquals(2352, b("dom-casmurro").remainingAtSpeedSec) // 2.940 s ÷ 1,25
        // 1 s restante a 2x = 0,5 s → ainda "menos de 1 min" (não "0min")
        val quase = b("dom-casmurro").copy(position = Position(9, 384), speed = 2f)
        assertEquals("menos de 1 min", formatDuration(quase.remainingAtSpeedSec))
    }

    @Test fun passos_de_velocidade() {
        // beta6: passos intermediários 0,8 · 0,9 · 1,1
        assertEquals(1.1f, stepSpeed(1f, +1))
        assertEquals(0.9f, stepSpeed(1f, -1))
        assertEquals(0.8f, stepSpeed(0.9f, -1))
        assertEquals(0.75f, stepSpeed(0.8f, -1))
        assertEquals(1.25f, stepSpeed(1.1f, +1))
        assertEquals(0.75f, stepSpeed(0.75f, -1)) // não passa do mínimo
        assertEquals(2f, stepSpeed(2f, +1)) // nem do máximo
        assertEquals(1.1f, stepSpeed(1.15f, +1)) // valor fora da lista parte do 1.0x
        assertEquals(2456, b("memorias-postumas").totalAtSpeedSec(1.25f)) // 3.070 s ÷ 1,25
    }

    @Test fun descubra() {
        assertEquals(3, Discover.available(books).size)
        val q = Discover.all.first().toBook(42L)
        assertEquals(BookStatus.NEEDS_NARRATION, q.status)
        assertEquals(486, q.fileSizeKb) // 304 × 1,6 arredondado, como no protótipo
        assertEquals(42L, q.importedAt)
        assertNull(q.lastPlayedAt)
        assertEquals(2, Discover.available(books + q).size) // some do Descubra depois de adicionado
    }
}
