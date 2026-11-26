package com.hubwise.books.narration

import com.hubwise.books.ui.player.formatClock
import com.hubwise.books.ui.player.sleepLabel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerRulesTest {
    // 6 trechos de 10 s cada (durações conhecidas)
    private val lengths = List(6) { 140 }
    private val tenSec = DoubleArray(6) { 10.0 }

    @Test fun voltar_15s_recua_trechos_inteiros() {
        // no trecho 4: voltar 15 s precisa de 2 trechos (20 s) → trecho 2
        assertEquals(2, SeekPlan.target(4, -15, lengths, tenSec, 14.0))
        // no começo do capítulo fica no 0
        assertEquals(0, SeekPlan.target(1, -15, lengths, tenSec, 14.0))
        assertEquals(0, SeekPlan.target(0, -15, lengths, tenSec, 14.0))
    }

    @Test fun avancar_30s_pula_para_um_trecho_pelo_menos_30s_a_frente() {
        // do trecho 0: os trechos 0,1,2 somam 30 s → começa no 3
        assertEquals(3, SeekPlan.target(0, 30, lengths, tenSec, 14.0))
        // perto do fim: passa do capítulo (= lengths.size)
        assertEquals(6, SeekPlan.target(4, 30, lengths, tenSec, 14.0))
    }

    @Test fun trecho_nao_gerado_usa_estimativa_por_caracteres() {
        val unknown = DoubleArray(6) { -1.0 }
        // 140 caracteres a 14 por segundo = 10 s por trecho → mesmo resultado
        assertEquals(3, SeekPlan.target(0, 30, lengths, unknown, 14.0))
        // ritmo medido nos trechos já gerados
        assertEquals(10.0, SeekPlan.charsPerSec(List(6) { "a".repeat(100) }, DoubleArray(6) { if (it < 2) 10.0 else -1.0 }, 1f), 0.001)
        // sem medida suficiente: estimativa da voz × velocidade
        assertEquals(28.0, SeekPlan.charsPerSec(List(1) { "a" }, DoubleArray(1) { -1.0 }, 2f), 0.001)
    }

    @Test fun relogio_e_rotulo_do_timer() {
        assertEquals("1:15", formatClock(75))
        assertEquals("1:02:05", formatClock(3725))
        assertEquals("0:00", formatClock(-3))
        assertEquals("15:00", sleepLabel(SleepState(SleepMode.MINUTES, 15, 15 * 60)))
        assertEquals("0:01", sleepLabel(SleepState(SleepMode.MINUTES, 15, 1)))
        assertEquals("Fim do cap.", sleepLabel(SleepState(SleepMode.CHAPTER)))
        assertEquals(null, sleepLabel(SleepState()))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun timer_de_minutos_pausa_ao_zerar() {
        val scope = TestScope(StandardTestDispatcher())
        var paused = 0
        var chapterEnd: Boolean? = null
        val timer = SleepTimer(scope, onExpire = { paused++ }, setChapterEnd = { chapterEnd = it }, now = { scope.testScheduler.currentTime })
        timer.set(SleepMode.MINUTES, 15)
        scope.runCurrent()
        assertEquals(15 * 60, timer.state.value.remainingSec)
        assertEquals(false, chapterEnd)
        scope.advanceTimeBy(10 * 60_000L)
        scope.runCurrent()
        assertEquals(5 * 60, timer.state.value.remainingSec)
        assertEquals(0, paused)
        scope.advanceTimeBy(5 * 60_000L + 1_000)
        scope.runCurrent()
        assertEquals(1, paused)
        assertEquals(SleepMode.OFF, timer.state.value.mode)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun timer_fim_do_capitulo_liga_e_desliga() {
        val scope = TestScope(StandardTestDispatcher())
        var chapterEnd = false
        val timer = SleepTimer(scope, onExpire = {}, setChapterEnd = { chapterEnd = it })
        timer.set(SleepMode.CHAPTER)
        assertTrue(chapterEnd)
        timer.chapterEndReached()
        assertEquals(SleepMode.OFF, timer.state.value.mode)
        timer.set(SleepMode.MINUTES, 30)
        assertFalse(chapterEnd) // trocar para minutos desliga o fim do capítulo
        timer.set(SleepMode.OFF)
        assertEquals(SleepState(), timer.state.value)
    }

    @Test fun barra_anda_dentro_do_trecho_e_congela_na_pausa() {
        val tocando = NarratorState("b", 0, NarratorPhase.PLAYING, sentence = 3, sentences = 10, sentenceSec = 4.0, sentenceAt = 10_000L)
        assertEquals(0f, tocando.sentenceProgress(10_000L), 0.001f)
        assertEquals(0.5f, tocando.sentenceProgress(12_000L), 0.001f)
        assertEquals(1f, tocando.sentenceProgress(30_000L), 0.001f) // nunca passa do trecho
        val pausado = tocando.copy(phase = NarratorPhase.PAUSED, heardSec = 1.0)
        assertEquals(0.25f, pausado.sentenceProgress(99_000L), 0.001f) // pausado não anda
    }
}
