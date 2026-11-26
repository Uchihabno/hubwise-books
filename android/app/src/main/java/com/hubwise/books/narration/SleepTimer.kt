package com.hubwise.books.narration

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/*
 * A5 · H5 — timer de desligamento (opções do protótipo: Player.tsx SLEEP_OPTIONS).
 * Minutos: conta o tempo de relógio e pausa a leitura ao zerar.
 * Fim do capítulo: o Narrator para ao terminar o capítulo atual.
 * Vive no app (não na tela): funciona com a tela apagada, junto do serviço de mídia.
 */

enum class SleepMode { OFF, MINUTES, CHAPTER }

data class SleepState(
    val mode: SleepMode = SleepMode.OFF,
    /** opção escolhida (15, 30, 45 ou 60) */
    val chosenMin: Int = 0,
    val remainingSec: Int = 0,
)

class SleepTimer(
    private val scope: CoroutineScope,
    /** pausa a leitura (minutos) */
    private val onExpire: () -> Unit,
    /** liga/desliga a parada no fim do capítulo */
    private val setChapterEnd: (Boolean) -> Unit,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val _state = MutableStateFlow(SleepState())
    val state: StateFlow<SleepState> = _state
    private var ticker: Job? = null

    fun set(mode: SleepMode, minutes: Int = 0) {
        ticker?.cancel()
        setChapterEnd(mode == SleepMode.CHAPTER)
        when (mode) {
            SleepMode.OFF -> _state.value = SleepState()
            SleepMode.CHAPTER -> _state.value = SleepState(SleepMode.CHAPTER)
            SleepMode.MINUTES -> {
                val endsAt = now() + minutes * 60_000L
                _state.value = SleepState(SleepMode.MINUTES, minutes, minutes * 60)
                ticker = scope.launch {
                    while (isActive) {
                        val left = ((endsAt - now() + 999) / 1000).toInt()
                        if (left <= 0) {
                            _state.value = SleepState()
                            onExpire()
                            break
                        }
                        _state.value = _state.value.copy(remainingSec = left)
                        delay(1_000)
                    }
                }
            }
        }
    }

    /** o Narrator parou no fim do capítulo: o timer se desliga */
    fun chapterEndReached() {
        if (_state.value.mode == SleepMode.CHAPTER) _state.value = SleepState()
    }
}
