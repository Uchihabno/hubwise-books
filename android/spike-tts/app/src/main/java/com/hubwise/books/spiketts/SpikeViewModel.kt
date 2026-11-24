package com.hubwise.books.spiketts

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class Fase { PARADO, CARREGANDO, GERANDO, TOCANDO }

data class SpikeUiState(
    val vozes: List<Voice> = Vozes.todas,
    val voz: Voice = Vozes.todas.first(),
    val threads: Int = 1,
    val texto: String = TextoExemplo.PARAGRAFO,
    val caminhoModelos: String = "",
    val fase: Fase = Fase.PARADO,
    val erro: String? = null,
    val taxaAmostragemHz: Int? = null,
    val ultima: RunMetrics? = null,
    val execucoes: List<RunMetrics> = emptyList(),
    val stats: RunStats? = null,
) {
    val ocupado: Boolean get() = fase != Fase.PARADO
}

/**
 * Orquestra uma geração (design, seção 9): verifica o modelo, aplica o dicionário, carrega
 * se preciso, mede memória e tempos, registra no Logcat e toca o áudio.
 */
class SpikeViewModel(app: Application) : AndroidViewModel(app) {

    private val locator: ModelLocator? = ModelLocator.doContexto(app)
    private val engine = TtsEngine()
    private val memoria = MemorySampler()
    private val player = AudioPlayer()

    /** Impede duas operações simultâneas no motor nativo (Requisito 2.8). */
    private val mutex = Mutex()

    private var memAposCargaMb = 0L
    private var contadorExec = 0

    private val _estado = MutableStateFlow(SpikeUiState())
    val estado: StateFlow<SpikeUiState> = _estado.asStateFlow()

    init {
        val loc = locator
        if (loc == null || !loc.garantirPasta()) {
            _estado.update {
                it.copy(erro = "O armazenamento do app está indisponível: não foi possível criar a pasta de modelos.")
            }
        } else {
            _estado.update { it.copy(caminhoModelos = loc.pastaModelos.absolutePath) }
            Log.i(TAG, "pasta_modelos=${loc.pastaModelos.absolutePath}")
        }
    }

    fun selecionarVoz(voz: Voice) {
        val atual = _estado.value
        if (atual.ocupado || voz.id == atual.voz.id) return
        _estado.update { it.copy(voz = voz).semResultados() }
        trocarCombinacao()
    }

    fun selecionarThreads(threads: Int) {
        val atual = _estado.value
        if (atual.ocupado || threads == atual.threads) return
        _estado.update { it.copy(threads = threads).semResultados() }
        trocarCombinacao()
    }

    fun alterarTexto(texto: String) {
        _estado.update { it.copy(texto = texto) }
    }

    fun gerarETocar() {
        val inicio = _estado.value
        if (inicio.ocupado) return
        // t0 do primeiro áudio: o toque no botão (Requisito 3.14.3).
        val t0 = System.nanoTime()
        val voz = inicio.voz
        val threads = inicio.threads
        val texto = inicio.texto
        _estado.update { it.copy(fase = Fase.CARREGANDO, erro = null) }

        viewModelScope.launch {
            try {
                mutex.withLock { executar(voz, threads, texto, t0) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val mensagem = e.message ?: e.javaClass.simpleName
                Log.e(TAG, RunMetrics.linhaErro(voz.id, threads, mensagem), e)
                _estado.update { it.copy(erro = mensagem) }
            } finally {
                _estado.update { it.copy(fase = Fase.PARADO) }
            }
        }
    }

    private suspend fun executar(voz: Voice, threads: Int, texto: String, t0: Long) {
        val loc = locator ?: throw TtsException("O armazenamento do app está indisponível.")
        val pasta = when (val v = withContext(Dispatchers.IO) { loc.verificar(voz) }) {
            is VerificacaoModelo.Pronto -> v.pasta
            else -> throw TtsException(v.mensagem(voz) ?: "Modelo indisponível.")
        }

        // O texto da tela não muda; só o texto enviado ao motor (Requisito 5.6 e 5.7).
        val textoEfetivo = PronunciationDictionary.aplicar(texto)
        if (textoEfetivo.isBlank()) throw TtsException("Digite um texto antes de gerar.")
        Log.d(TAG, "texto_efetivo=" + textoEfetivo.take(LIMITE_LOG_TEXTO))

        var cargaNs: Long? = null
        if (!engine.estaCarregado(voz, threads)) {
            _estado.update { it.copy(fase = Fase.CARREGANDO) }
            val carga = withContext(Dispatchers.Default) { engine.carregar(voz, pasta, threads) }
            cargaNs = carga.cargaNs
            memAposCargaMb = withContext(Dispatchers.Default) { memoria.pssAtualMb() }
            contadorExec = 0
            _estado.update {
                it.copy(taxaAmostragemHz = carga.taxaAmostragemHz, execucoes = emptyList(), stats = null)
            }
            Log.i(
                TAG,
                "carga voz=${voz.id} threads=$threads carga_ms=${RunMetrics.nsParaMs(carga.cargaNs)} " +
                    "mem_mb=$memAposCargaMb sr_hz=${carga.taxaAmostragemHz} falantes=${carga.numFalantes}",
            )
        }

        contadorExec += 1
        val exec = contadorExec
        _estado.update { it.copy(fase = Fase.GERANDO) }

        val amostragem = memoria.iniciar(viewModelScope)
        val geracao = try {
            withContext(Dispatchers.Default) { engine.gerar(textoEfetivo, voz.speakerId) }
        } catch (e: Throwable) {
            withContext(NonCancellable) { amostragem.parar() }
            throw e
        }
        val picoMb = amostragem.parar()

        val metricas = RunMetrics(
            vozId = voz.id,
            threads = threads,
            exec = exec,
            cargaNs = cargaNs,
            geracaoNs = geracao.geracaoNs,
            numAmostras = geracao.amostras.size,
            taxaAmostragemHz = geracao.taxaAmostragemHz,
            memMb = memAposCargaMb,
            memPicoMb = picoMb,
            primeiroAudioNs = geracao.primeiroTrechoNanoTime?.let { it - t0 },
            chars = texto.length,
        )
        Log.i(TAG, metricas.linhaLog())

        val execucoes = _estado.value.execucoes + metricas
        val stats = RunStats.calcular(execucoes)
        if (exec == RunStats.ULTIMA_MEDIDA && stats != null) {
            Log.i(TAG, stats.linhaResumo(voz.id, threads))
        }
        _estado.update {
            it.copy(
                fase = Fase.TOCANDO,
                ultima = metricas,
                execucoes = execucoes,
                stats = stats,
                taxaAmostragemHz = geracao.taxaAmostragemHz,
            )
        }

        player.tocar(geracao.amostras, geracao.taxaAmostragemHz)
    }

    /** Voz ou threads mudaram: libera o modelo e zera o contador de execuções. */
    private fun trocarCombinacao() {
        contadorExec = 0
        viewModelScope.launch {
            mutex.withLock { withContext(Dispatchers.Default) { engine.liberar() } }
        }
    }

    override fun onCleared() {
        // A chamada nativa não pode ser interrompida. Se houver uma geração em andamento,
        // o modelo é liberado quando ela terminar e soltar o Mutex.
        CoroutineScope(Dispatchers.Default).launch {
            mutex.withLock { engine.liberar() }
        }
    }

    private fun SpikeUiState.semResultados() = copy(
        erro = null,
        ultima = null,
        execucoes = emptyList(),
        stats = null,
        taxaAmostragemHz = null,
    )

    companion object {
        const val TAG = "SpikeTTS"
        private const val LIMITE_LOG_TEXTO = 200
    }
}
