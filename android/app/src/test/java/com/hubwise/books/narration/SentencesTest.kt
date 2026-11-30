package com.hubwise.books.narration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SentencesTest {
    @Test fun divide_em_frases_e_junta_as_curtas() {
        val parts = Sentences.split("Era uma vez uma biblioteca na Rua das Flores. Ela abria cedo! E fechava tarde? Sempre.")
        assertEquals(listOf("Era uma vez uma biblioteca na Rua das Flores.", "Ela abria cedo! E fechava tarde? Sempre."), parts)
    }

    @Test fun frase_longa_e_quebrada_sem_perder_texto() {
        val longa = (1..60).joinToString(", ") { "palavra$it" } + "."
        val parts = Sentences.split(longa)
        assertTrue(parts.size > 1)
        assertTrue(parts.all { it.length <= 280 })
        assertEquals(longa.replace(" ", ""), parts.joinToString("").replace(" ", ""))
    }

    @Test fun ignora_trechos_sem_letras() {
        assertEquals(listOf("Fim do livro, obrigado por ouvir até aqui."), Sentences.split("* * *\n\nFim do livro, obrigado por ouvir até aqui."))
    }

    // BUG-02: o título do capítulo não gruda na primeira frase
    @Test fun titulo_do_capitulo_vira_trecho_proprio() {
        val seg = Sentences.segments("22\n\nAs brumas pareciam arder na noite, como nuvens antes do alvorecer. Wax se deixou cair.\n\n— Não. Por quê?")
        assertEquals(Segment("22", 0, true), seg[0])
        assertEquals("As brumas pareciam arder na noite, como nuvens antes do alvorecer.", seg[1].text)
        assertEquals(1, seg[1].paragraph)
        assertEquals(false, seg[1].heading)
        assertEquals(Segment("— Não. Por quê?", 2, false), seg.last())
    }

    // MEL-02: trechos nunca juntam dois parágrafos do livro
    @Test fun trechos_respeitam_os_paragrafos() {
        val seg = Sentences.segments("Primeiro parágrafo curto.\n\nSegundo parágrafo, também curto.")
        assertEquals(listOf(0, 1), seg.map { it.paragraph })
        assertEquals(listOf(false, false), seg.map { it.heading }) // termina com ponto: não é título
    }

    @Test fun pagina_de_pdf_no_meio_da_frase_e_juntada() {
        assertEquals(
            listOf("Ele caminhou pela rua escura até a casa do governador, sem pressa."),
            Sentences.paragraphs("Ele caminhou pela rua escura até a casa\n\ndo governador, sem pressa."),
        )
        // frase terminada + maiúscula: são dois parágrafos de verdade
        assertEquals(2, Sentences.paragraphs("Fim da frase.\n\nOutro parágrafo.").size)
    }

    @Test fun texto_sem_titulo_nao_inventa_titulo() {
        // parágrafo curto sem ponto no MEIO do capítulo não é título
        val seg = Sentences.segments("Ele chegou cedo à casa.\n\nEle esperou na porta por horas.\n\nAinda mais.\n\nE então\n\nFim do dia.")
        assertTrue(seg.none { it.heading })
    }

    // revisão: título só no começo, e fala nunca é título
    @Test fun titulo_so_no_comeco_do_capitulo() {
        val seg = Sentences.segments("Capítulo 1\n\nEle chegou cedo.\n\nE então\n\nMaria saiu.")
        assertEquals(listOf(true, false, false, false), seg.map { it.heading })
        assertTrue(Sentences.segments("— Wax\n\nEle virou.").none { it.heading })
    }

    // TXT com um parágrafo por linha (sem linha em branco)
    @Test fun txt_com_um_paragrafo_por_linha() {
        val ps = Sentences.paragraphs("22\nAs brumas ardiam.\nWax caiu na escada\nda mansão.\n— Não, senhor.")
        assertEquals(listOf("22", "As brumas ardiam.", "Wax caiu na escada da mansão.", "— Não, senhor."), ps)
        assertTrue(Sentences.segments("22\nAs brumas ardiam na noite fria.\nWax caiu.").first().heading)
    }

    // PDF: título no começo da página e fala em linha nova viram parágrafos
    @Test fun pdf_separa_titulo_e_falas() {
        val t = com.hubwise.books.importer.Chapters.joinPdfLines("22\nAs brumas pareciam arder na noite, como\nnuvens antes do alvorecer.\n— Não, senhor.")
        assertEquals(listOf("22", "As brumas pareciam arder na noite, como nuvens antes do alvorecer.", "— Não, senhor."), Sentences.paragraphs(t))
    }

    // posição salva com a divisão antiga aponta para o mesmo ponto do texto
    @Test fun converte_posicao_salva_para_a_divisao_nova() {
        val text = "22\n\n" + (1..12).joinToString("\n\n") { "— Fala número $it." } + "\n\nFim do capítulo, sem mais nada a dizer aqui."
        val old = Sentences.legacySplit(text)
        val new = Sentences.split(text)
        val k = old.indexOfFirst { it.contains("Fala número 9.") }
        val j = Sentences.remap(old, new, k)
        // o trecho novo começa no mesmo lugar (ou um pouco antes, nunca depois)
        assertTrue(new[j].contains("Fala número") || new[j].startsWith("Fim"))
        assertTrue(Sentences.lettersBefore(new, j) <= Sentences.lettersBefore(old, k))
        assertTrue(Sentences.lettersBefore(new, j + 1) > Sentences.lettersBefore(old, k))
        assertEquals(0, Sentences.remap(old, new, 0))
    }
}
