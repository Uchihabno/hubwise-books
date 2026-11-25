package com.hubwise.books.data

import com.hubwise.books.data.local.BookWithChapters
import com.hubwise.books.data.local.chapterEntities
import com.hubwise.books.data.local.toDomain
import com.hubwise.books.data.local.toEntity
import com.hubwise.books.domain.BookStatus
import com.hubwise.books.domain.CoverMotif
import com.hubwise.books.domain.VoiceId
import org.junit.Assert.assertEquals
import org.junit.Test

class MappersTest {
    private val dom = DemoBooks.all.first()

    @Test fun ida_e_volta_pelo_banco_nao_perde_nada() {
        DemoBooks.all.forEach { b ->
            val back = BookWithChapters(b.toEntity(), b.chapterEntities()).toDomain()
            assertEquals(b, back)
        }
    }

    @Test fun capitulos_voltam_na_ordem_mesmo_se_o_banco_devolver_embaralhado() {
        val back = BookWithChapters(dom.toEntity(), dom.chapterEntities().shuffled()).toDomain()
        assertEquals(dom.chapters, back.chapters)
    }

    @Test fun valores_desconhecidos_no_banco_viram_padrao_seguro() {
        val ruim = dom.toEntity().copy(status = "???", voice = "robo", coverMotif = "x", chapterIndex = 99, positionSec = -5, coverHue = 400)
        val b = BookWithChapters(ruim, dom.chapterEntities()).toDomain()
        assertEquals(BookStatus.NEEDS_NARRATION, b.status)
        assertEquals(VoiceId.FABER, b.voice)
        assertEquals(CoverMotif.ARCS, b.cover.motif)
        assertEquals(dom.chapters.lastIndex, b.position.chapterIndex)
        assertEquals(0, b.position.sec)
        assertEquals(40, b.cover.hue)
    }
}
