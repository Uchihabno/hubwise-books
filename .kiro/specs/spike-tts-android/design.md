# Documento de Design: Spike TTS Android (HubWise Books)

Este design implementa os requisitos de `requirements.md` (versão 3). Tudo que depende da API real do sherpa-onnx, de versões de ferramentas ou de arquivos dentro dos modelos está marcado como **[a confirmar na implementação]**. A tabela da seção 14 reúne esses itens.

## 1. Visão geral

O app tem uma tela e um fluxo: o usuário escolhe voz e threads, toca em "Gerar e tocar", e o app carrega o modelo (se preciso), gera o áudio, mede, registra e toca.

```
 Toque em "Gerar e tocar"
        │ t0
        ▼
 Dicionário de pronúncia ──► Carga do modelo (só se voz/threads mudaram)
                                   │ PSS após a carga (mem_mb)
                                   ▼
                       Geração (amostragem de PSS em paralelo)
                                   │ 1º trecho de áudio → primeiro_audio_ms
                                   ▼
                       Cálculo de RTF, duração, estatísticas
                                   ▼
                       Log (tag SpikeTTS) + painel na tela
                                   ▼
                       Reprodução (AudioTrack), depois da geração
```

Decisão central: **a reprodução só começa depois que a geração termina.** Tocar durante a geração competiria por CPU com o modelo e distorceria o RTF.

## 2. Decisões de design

| # | Decisão | Alternativa descartada | Motivo |
|---|---------|------------------------|--------|
| D1 | Um módulo Gradle (`app`), sem camadas extras. | Multi-módulo, Clean Architecture, injeção de dependência. | O spike é descartável (Requisito 10.4). |
| D2 | `ViewModel` simples com `StateFlow` e coroutines. | Lógica dentro dos composables. | Mantém a UI viva na rotação e tira o trabalho pesado da thread principal. |
| D3 | Reprodução após a geração, com `AudioTrack` em `MODE_STATIC`. | Streaming durante a geração. | Não interfere no RTF. |
| D4 | Modelos em `getExternalFilesDir(null)/modelos/<voz>/`. | Empacotar no APK. | Decisão da revisão 2. |
| D5 | Biblioteca sherpa-onnx como AAR local baixado por script, em `app/libs/` (ignorado pelo Git). | Dependência Maven. | A release oficial publica o AAR. Não foi confirmada uma coordenada Maven. **[a confirmar]** |
| D6 | Apenas ABI `arm64-v8a`. | Incluir `armeabi-v7a` e `x86_64`. | Reduz o APK. Emulador x86 não vale para medir desempenho (Requisito 10.5). |
| D7 | O app calcula e exibe média e pior caso das execuções 2 a 4. | Calcular só à mão. | Barato de fazer e reduz erro na planilha. O Logcat continua sendo a fonte. |
| D8 | Dicionário aplicado com uma única regex, em uma passada. | Dois `replace` em sequência. | Evita que uma substituição reprocesse o resultado da outra. |

## 3. Versão do sherpa-onnx e risco do espeak-ng

Este é o maior risco técnico do spike.

**O que foi observado** (no código do sherpa-onnx v2.0.3 e na documentação de modelos, durante a análise):

- A última release observada é a **v2.0.3**. Ela publica `sherpa-onnx-2.0.3.aar` (cerca de 50 MB, com várias ABIs) e variantes (`static-link-onnxruntime`, `rknn`).
- O código da v2.0.3 marca `data_dir` como obsoleto e ignorado, com a mensagem "espeak-ng is no longer used" desde a v2.0.0. O `lang` do Kokoro também é ignorado nessa versão, e o idioma passa a ser determinado pelos arquivos de léxico fornecidos.
- A documentação do pacote `kokoro-multi-lang-v1_0` diz que ele só tem suporte a inglês e chinês, e lista léxicos `lexicon-us-en.txt`, `lexicon-gb-en.txt` e `lexicon-zh.txt`, sem léxico em português. O pacote ainda contém a pasta `espeak-ng-data`.
- O release `tts-models` tem os pacotes `vits-piper-pt_BR-faber-medium.tar.bz2`, `vits-piper-pt_BR-cadu-medium.tar.bz2` e `kokoro-multi-lang-v1_0.tar.bz2`, além de variantes `-fp16` e `-int8`.

**O que isso pode significar** (hipótese, **[a confirmar na implementação]**):

- Os pacotes Piper pt_BR e o Kokoro em português podem depender do espeak-ng para fonemizar o texto. Se a v2.0.x não o usa mais, as vozes Piper podem não funcionar nessa versão sem um léxico em português, e o Kokoro `pm_santa` em pt-br pode não ter suporte.
- Nesse caso, a versão a usar seria uma anterior à v2.0.0, que ainda use espeak-ng-data. Isso muda a nota de licenças, porque o espeak-ng é GPL v3 ou posterior (Requisito 9).

**Procedimento de decisão** (primeira tarefa de implementação):

1. Abrir as notas de release e o código das versões v2.0.3 e da última v1.x. Verificar se os pacotes dos 3 modelos listam arquivos aceitos pela v2.0.3 (por exemplo `lexicon`) e se há instruções para pt_BR.
2. Escolher uma única versão que carregue o maior número de vozes. Registrar a escolha e o motivo no README e em `LICENCAS.md`.
3. Se uma voz não funcionar na versão escolhida, o app DEVE exibir o erro de forma legível (Requisito 2.10) e o RESULTADOS.md registra "não suportado nesta versão". Isso é um resultado válido do spike, e não uma falha de entrega.
4. A versão fica fixada em `gradle/libs.versions.toml` (ou no script) e no nome do AAR baixado.

## 4. Estrutura do projeto

```
android/spike-tts/
├── README.md                      (Requisito 7)
├── RESULTADOS.md                  (Requisito 8)
├── LICENCAS.md                    (Requisito 9)
├── .gitignore                     (Requisito 6.2 e 10.3)
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── gradle/
│   ├── libs.versions.toml         (versões fixadas)
│   └── wrapper/gradle-wrapper.properties
├── scripts/
│   ├── baixar-sherpa-onnx.ps1     (baixa o AAR para app/libs/)
│   └── baixar-modelos.ps1         (baixa e extrai os 3 modelos para modelos/)
├── modelos/                       (ignorado pelo Git; saída do script)
└── app/
    ├── build.gradle.kts
    ├── libs/                      (ignorado pelo Git; AAR)
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   └── java/<pacote>/
        │       ├── MainActivity.kt
        │       ├── SpikeScreen.kt          (Compose)
        │       ├── SpikeViewModel.kt
        │       ├── Voice.kt                (catálogo das 3 vozes)
        │       ├── ModelLocator.kt         (pasta e verificação de arquivos)
        │       ├── TtsEngine.kt            (único ponto que usa a API do sherpa-onnx)
        │       ├── PronunciationDictionary.kt
        │       ├── MemorySampler.kt
        │       ├── RunMetrics.kt           (dados, RTF, formatação da linha de log)
        │       ├── RunStats.kt             (média e pior caso)
        │       └── AudioPlayer.kt
        └── test/java/<pacote>/
            ├── PronunciationDictionaryTest.kt
            ├── RunMetricsTest.kt
            ├── RunStatsTest.kt
            └── ModelLocatorTest.kt
```

Os scripts são `.ps1`, porque o ambiente do autor é Windows (PowerShell). O `tar` do Windows 10 ou superior extrai `.tar.bz2`. Os scripts DEVEM funcionar também no PowerShell 7 em outros sistemas. Um equivalente `.sh` não é obrigatório. **[a confirmar: aceitar só PowerShell]**

O Kotlin da API do sherpa-onnx (`Tts.kt` e classes de configuração) vem **dentro do AAR**, para casar com a biblioteca nativa. Não se copia código-fonte do repositório do sherpa-onnx para o projeto. **[a confirmar: o AAR traz as classes Kotlin; se não trouxer, copiar o `Tts.kt` da mesma tag e registrar a licença]**

## 5. Configuração do Gradle

Todas as versões fixadas, sem faixas dinâmicas (Requisito 10.1). Valores propostos, **[a confirmar na implementação, conforme a versão do Android Studio instalada]**:

| Item | Proposta |
|------|----------|
| `minSdk` | 26 |
| `compileSdk` / `targetSdk` | 35 |
| Android Gradle Plugin | série 8.x compatível com o Android Studio instalado |
| Gradle (wrapper) | versão exigida pelo AGP escolhido |
| Kotlin | 2.0.x, com o plugin do compilador do Compose |
| Compose | BOM fixado |
| JDK | 17 (o JetBrains Runtime que vem com o Android Studio) |
| `applicationId` / `namespace` | `com.hubwise.books.spiketts` |
| `abiFilters` | `arm64-v8a` |
| Build usado para medir o APK | `assembleDebug` |

Notas:

- O manifesto NÃO declara a permissão `INTERNET` (Requisito 1.6). A leitura da pasta do app (`getExternalFilesDir`) não pede permissão de armazenamento. **[a confirmar em aparelho, nas versões 8 a 14 do Android]**
- O APK de debug serve para medir, porque o tamanho é dominado pelas bibliotecas nativas (sherpa-onnx e onnxruntime). O README DEVE dizer isso e que o valor é uma referência, e não o tamanho de produção.
- Com `minSdk 26`, as bibliotecas nativas costumam ir sem compressão no APK, o que aumenta o arquivo e reduz o espaço extra após a instalação. O README DEVE avisar para quem comparar APKs.
- **Wrapper do Gradle:** neste ambiente não há Gradle para gerar `gradlew` e `gradle-wrapper.jar`. O projeto traz `gradle-wrapper.properties`, e o Android Studio baixa a distribuição ao sincronizar. O README DEVE explicar que o build é feito pelo Android Studio, e que `gradlew` pode ser gerado com `gradle wrapper` se o Gradle estiver instalado. **[a confirmar]**

## 6. Modelos no aparelho

### 6.1 Localização

```
/sdcard/Android/data/com.hubwise.books.spiketts/files/modelos/
├── piper-faber/
├── piper-cadu/
└── kokoro-multi-lang-v1_0/
```

O caminho vem de `getExternalFilesDir(null)`, e não é escrito no código. O app cria `modelos/` ao iniciar e mostra o caminho completo na tela (Requisito 6.4).

O script `baixar-modelos.ps1` gera a mesma estrutura em `android/spike-tts/modelos/`, para o usuário copiar a pasta inteira pelo Device Explorer ou por `adb push`.

### 6.2 Origem dos arquivos

| Voz | Arquivo do release `tts-models` | Pasta de destino |
|-----|----------------------------------|------------------|
| Piper faber | `vits-piper-pt_BR-faber-medium.tar.bz2` | `piper-faber/` |
| Piper cadu | `vits-piper-pt_BR-cadu-medium.tar.bz2` | `piper-cadu/` |
| Kokoro | `kokoro-multi-lang-v1_0.tar.bz2` | `kokoro-multi-lang-v1_0/` |

Os pacotes sem sufixo (`-fp16`, `-int8`) são os escolhidos, por serem os modelos "normais". As variantes quantizadas ficam fora do escopo, mas são uma otimização óbvia para o produto. Vale registrar em RESULTADOS.md como observação.

O script:

1. Consulta o release `tts-models` e obtém o tamanho de cada arquivo. **[a confirmar: se a API também fornece hash para verificação]**
2. Baixa para um arquivo temporário (`.part`), verifica o tamanho, e só então renomeia. Isso evita um download parcial parecer válido (Requisito 6.8).
3. Extrai com `tar -xjf` e confere a existência dos arquivos obrigatórios.
4. Se a pasta de destino já estiver completa, pula o download (idempotência, Requisito 6.7).
5. Mostra no fim o tamanho de cada modelo em MB, para copiar ao RESULTADOS.md.

O tarball extrai uma pasta com o nome do pacote. O script a renomeia para o nome de destino da tabela.

### 6.3 Arquivos obrigatórios por voz

Usados por `ModelLocator` para a mensagem "faltam estes arquivos" (Requisito 6.11). **Todos [a confirmar na implementação, ao abrir os pacotes reais]**:

| Voz | Arquivos esperados (hipótese) |
|-----|-------------------------------|
| Piper faber e cadu | o `.onnx` do modelo, `tokens.txt` e, conforme a versão do sherpa-onnx, `espeak-ng-data/` ou um léxico |
| Kokoro | `model.onnx`, `voices.bin`, `tokens.txt` e, conforme a versão, `espeak-ng-data/` ou arquivos de léxico |

O `ModelLocator` NÃO deve ter nomes de arquivo fixos escondidos no código. Eles ficam na lista de cada `Voice` (seção 7), e a verificação é só "o caminho existe".

## 7. Catálogo de vozes (`Voice.kt`)

Dados puros, sem lógica:

```kotlin
// Esboço. Nomes de campos e de classes de configuração: a confirmar na implementação.
data class Voice(
    val id: String,              // "piper-faber", "piper-cadu", "kokoro-pm_santa"
    val rotulo: String,          // texto do seletor
    val pasta: String,           // subpasta em modelos/
    val tipo: TipoModelo,        // PIPER_VITS ou KOKORO
    val arquivosObrigatorios: List<String>,
    val speakerId: Int,          // Piper: 0. Kokoro pm_santa: 44
)
```

Fatos conhecidos:

- Piper faber e cadu são vozes de um único falante, com `speakerId = 0`.
- No pacote `kokoro-multi-lang-v1_0`, a documentação mapeia `pm_santa` para o speaker ID **44** (`pm_alex` é 43). **[a confirmar no pacote real, pois o mapa pode mudar entre versões do modelo]**
- A velocidade é **1.0** para todas as vozes e não é campo de `Voice` (Requisito 3.15).
- O idioma do Kokoro (`pt-br`) e como informá-lo (parâmetro `lang`, léxico, ou outro) **[a confirmar, ver seção 3]**.

## 8. Componentes

### 8.1 `TtsEngine`

Único ponto que toca a API do sherpa-onnx. Isso isola o que é **[a confirmar]** em um arquivo.

Responsabilidades:

- `carregar(voz, threads): ResultadoCarga` monta a configuração do modelo, cria o `OfflineTts` e devolve `tempoCargaNs` e `taxaAmostragemHz`.
- `gerar(textoJaSubstituido, speakerId): ResultadoGeracao` gera o áudio com velocidade 1.0, e devolve as amostras, `tempoGeracaoNs` e `tempoPrimeiroTrechoNs`, que é nulo se não houver callback.
- `liberar()` libera o modelo nativo.

Pontos a confirmar na API:

| Ponto | O que se sabe | O que falta |
|-------|---------------|-------------|
| Classes de configuração do VITS/Piper e do Kokoro, e seus campos | Existem na API Kotlin observada (`OfflineTtsVitsModelConfig`, `OfflineTtsKokoroModelConfig`, `OfflineTtsModelConfig`, `OfflineTtsConfig`) | Campos exigidos pela versão escolhida |
| Número de threads | Campo `numThreads` no `OfflineTtsModelConfig` | Que o valor chega ao onnxruntime |
| Carga a partir de arquivos (não de `assets`) | Construtor `OfflineTts` aceita `assetManager = null` e carrega do sistema de arquivos | Confirmar na versão escolhida |
| Taxa de amostragem | `sampleRate()` no objeto e `GeneratedAudio.sampleRate` | Confirmar |
| Geração com callback | A API observada tem `generateWithCallback(text, sid, speed, callback)`, com callback que recebe `FloatArray` e devolve `Int` | Se existe na versão escolhida, o significado do retorno do callback (continuar ou parar) e a granularidade dos trechos |
| Velocidade | Parâmetro `speed` | Usar 1.0f |
| Liberação | `free()` e `release()` | Qual usar e se o `finalize` interfere |

Regra de uso do callback:

- Se existir, o `TtsEngine` DEVE usar **uma única chamada com callback** que (a) registra o instante do primeiro trecho, (b) acumula os trechos e (c) NÃO toca nada dentro do callback. O tempo de geração é o da chamada inteira.
- Se não existir, usa a geração simples e `tempoPrimeiroTrechoNs = null`, que vira `primeiro_audio_ms=nao_suportado` (Requisito 3.14.2).
- **Verificação de que o callback não distorce o RTF** (Requisito 3.14.4): na primeira rodada em um aparelho, comparar 3 execuções com callback e 3 sem, na mesma voz e com as mesmas threads. Se a média do tempo de geração diferir em mais de 5%, o app passa a medir o RTF com a geração simples e o primeiro áudio com uma execução extra com callback. O limiar de 5% é uma proposta. A comparação é feita à mão, e o resultado vai para as observações do RESULTADOS.md.
- O que o "primeiro trecho" significa depende da divisão interna do texto (por exemplo, por frase). Isso é uma característica do motor, e deve ser registrado como tal. **[a confirmar]**

### 8.2 `PronunciationDictionary`

```kotlin
object PronunciationDictionary {
    // Fonte única das entradas (Requisito 5.8). A ordem aqui não importa, quem ordena é o código.
    private val entradas = mapOf(
        "HubWise Books" to "Râb-uáiz búks",
        "HubWise" to "Râb-uáiz",
    )
    fun aplicar(texto: String): String
}
```

Algoritmo:

1. Ordenar as chaves da mais longa para a mais curta.
2. Montar uma única `Regex` com alternância, na ordem do item 1, cada chave escapada com `Regex.escape`, com a opção `IGNORE_CASE`.
3. Substituir cada ocorrência com um lambda que devolve o valor do dicionário, buscado pela chave em minúsculas. O lambda evita problemas com caracteres especiais no texto de substituição.
4. A chave "HubWise Books" casa com um único espaço entre as palavras (Requisito 5, observações).

Como a substituição é uma única passada, "Râb-uáiz búks" não é reprocessado.

Testes (`PronunciationDictionaryTest`), conforme o Requisito 5.9:

| Entrada | Saída esperada |
|---------|----------------|
| `"Abra o HubWise Books."` | `"Abra o Râb-uáiz búks."` |
| `"Abra o HubWise."` | `"Abra o Râb-uáiz."` |
| `"HubWise Books e HubWise"` | `"Râb-uáiz búks e Râb-uáiz"` |
| `"HubWise, HubWise, HubWise"` | `"Râb-uáiz, Râb-uáiz, Râb-uáiz"` |
| `"Nada a trocar"` | `"Nada a trocar"` |
| `"hubwise books"`, `"HUBWISE"`, `"hUbWiSe"` | `"Râb-uáiz búks"`, `"Râb-uáiz"`, `"Râb-uáiz"` |
| `""` | `""` |

### 8.3 `MemorySampler`

- `pssAtualMb()` chama `Debug.getMemoryInfo(info)` e devolve `info.totalPss / 1024` em MB. O PSS total inclui a memória nativa, que é onde o modelo vive. **[a confirmar: custo de cada chamada no aparelho]**
- `monitorar(escopo): Job` inicia uma coroutine em `Dispatchers.Default` que amostra a cada **100 ms** e guarda o maior valor. `parar()` devolve o pico. A amostragem DEVE incluir uma leitura logo antes de iniciar e uma logo depois de terminar a geração.
- A amostragem roda fora da thread que gera, mas disputa CPU com ela. O intervalo de 100 ms é uma proposta, e se o custo for visível no RTF, aumenta-se para 250 ms e isso é registrado.
- Limitação conhecida (Requisito 3.13.3): picos mais curtos que o intervalo podem passar despercebidos. O README DEVE dizer isso.
- `mem_mb` é lida logo depois da carga e antes da geração. Para execuções com modelo reutilizado, o app repete o valor da carga original e o log traz `carga_ms=reutilizado` (Requisito 3.13.4). O pico é sempre medido na própria geração.

### 8.4 `RunMetrics` e `RunStats`

`RunMetrics` guarda uma geração:

| Campo | Origem |
|-------|--------|
| `voz`, `threads`, `exec` | estado da sessão |
| `cargaMs` | `TtsEngine.carregar`, ou "reutilizado" |
| `geracaoMs` | do início da chamada de geração até o retorno, sem dicionário, carga nem reprodução |
| `audioSegundos` | `amostras.size / taxaAmostragemHz` |
| `rtf` | `geracaoSegundos / audioSegundos` |
| `memMb`, `memPicoMb` | `MemorySampler` |
| `primeiroAudioMs` | do toque (t0) ao primeiro trecho. Nulo quando não houver suporte |
| `taxaAmostragemHz` | `TtsEngine.carregar` |
| `chars` | tamanho do texto original |

Relógio: `System.nanoTime()` para todos os intervalos (Requisito 3.4). Os valores ficam em nanossegundos e são convertidos só na formatação.

A linha de log tem este formato, com `Locale.US` para o ponto decimal, uma casa de milissegundos inteira e `audio_s` e `rtf` com 2 casas:

```
voz=piper-faber threads=2 exec=2 carga_ms=reutilizado geracao_ms=5678 audio_s=38.40 rtf=0.15 mem_mb=210 mem_pico_mb=265 primeiro_audio_ms=900 sr_hz=22050 chars=598
```

Quando não houver primeiro áudio: `primeiro_audio_ms=nao_suportado`. Quando houver falha: `voz=... threads=... erro="<mensagem>"`.

`RunStats` recebe a lista de `RunMetrics` da combinação atual e devolve, para as execuções **2 a 4**: média de RTF, pior RTF (o maior), média de `primeiro_audio_ms` e maior `mem_pico_mb`. Execuções de 5 em diante aparecem na lista como "extra" e NÃO entram. Quando `exec = 4`, o app escreve uma linha de resumo no Logcat:

```
RESUMO voz=piper-faber threads=2 rtf_medio=0.15 rtf_pior=0.17 mem_pico_mb=265 primeiro_audio_ms_medio=910
```

Testes: `RunMetricsTest` (RTF, duração com taxa 22050 e 24000, formatação da linha, `nao_suportado`) e `RunStatsTest` (média, pior caso, exclusão do aquecimento e das execuções extras).

### 8.5 `AudioPlayer`

- `AudioTrack` com `ENCODING_PCM_FLOAT`, canal mono, na taxa de amostragem do modelo e `MODE_STATIC`. O buffer é o tamanho das amostras.
- Toca depois que a geração termina. Libera o `AudioTrack` ao fim e antes de uma nova reprodução.
- O app NÃO mede nem registra o tempo de reprodução.
- **[a confirmar: comportamento de `MODE_STATIC` com áudios longos, cerca de 40 s a 24 kHz em `Float` dá alguns MB]**. Se houver problema, usar `MODE_STREAM` e escrever após a geração.

### 8.6 `ModelLocator`

- `pastaModelos(context)` devolve `getExternalFilesDir(null)/modelos`, criando a pasta se faltar. Se `getExternalFilesDir` devolver nulo (armazenamento indisponível), o app mostra erro legível.
- `verificar(voz)` devolve a lista de arquivos que faltam. Lista vazia significa pronto. Se a pasta da voz não existir, devolve uma indicação "pasta ausente" com o caminho esperado.
- Teste (`ModelLocatorTest`) com pasta temporária: pasta ausente, arquivo faltando, tudo presente.

### 8.7 `SpikeViewModel`

Estado exposto (`StateFlow<SpikeUiState>`):

- voz selecionada, threads selecionadas, texto, caminho da pasta, taxa de amostragem do modelo atual;
- fase atual: `Parado`, `Carregando`, `Gerando`, `Tocando`, `Erro(mensagem)`;
- última `RunMetrics` e lista das execuções da combinação atual, com o `RunStats`.

Regras:

- Um `Mutex` impede duas gerações simultâneas, e o botão fica desabilitado fora da fase `Parado` (Requisito 2.8).
- Carga e geração rodam em `Dispatchers.Default`. A chamada nativa não é cancelável. Se o usuário sair do app durante a geração, o resultado é descartado.
- Mudar de voz ou de threads: libera o modelo anterior (`TtsEngine.liberar()`), zera o contador de `exec` e a lista de execuções. A próxima geração é a execução 1 (aquecimento) e inclui a carga.
- `onCleared` libera o modelo.
- O texto editado é guardado no estado. O dicionário é aplicado só na hora de gerar (Requisito 5.6).
- Qualquer exceção na carga ou na geração vira `Erro(mensagem)` e uma linha `Log.e` com a pilha. Ela NÃO derruba o app (Requisito 2.10).

## 9. Fluxo detalhado de uma geração

1. `t0 = nanoTime()` ao tocar no botão.
2. Verifica o modelo com `ModelLocator`. Se faltar algo, erro legível e fim.
3. Aplica o dicionário. Registra o texto efetivo no Logcat (`Log.d`, no máximo 200 caracteres) (Requisito 5.7).
4. Se não houver modelo carregado para a voz e as threads escolhidas: carrega (medindo `cargaMs`), lê a taxa de amostragem e lê `mem_mb`. Se houver, marca `cargaMs = reutilizado`.
5. Inicia o `MemorySampler`.
6. `tGer0 = nanoTime()`. Chama a geração (com callback quando houver). No primeiro trecho: `primeiroAudio = nanoTime() - t0`. Ao retornar: `geracaoNs = nanoTime() - tGer0`.
7. Para o `MemorySampler` e obtém `mem_pico_mb`.
8. Calcula duração e RTF, monta `RunMetrics`, escreve a linha no Logcat, atualiza a tela e, se `exec = 4`, escreve o `RESUMO`.
9. Toca o áudio. Fase volta a `Parado` quando a reprodução termina.

O `primeiro_audio_ms` inclui, portanto, o dicionário e, na execução 1, a carga (Requisito 3.14.3). Por isso o resumo usa só as execuções 2 a 4.

## 10. Interface (`SpikeScreen`)

Uma única tela de rolagem vertical, em Compose, sem tema ou design personalizado (fora do escopo):

```
┌──────────────────────────────────────┐
│ Spike TTS                            │
│ Pasta dos modelos:                   │
│ /sdcard/Android/data/.../modelos     │
│                                      │
│ Voz:      [ Piper faber (pt-BR)  ▼ ] │
│ Threads:  ( 1 )  ( 2 )  ( 4 )        │
│                                      │
│ ┌──────────────────────────────────┐ │
│ │ O HubWise Books transforma os... │ │
│ │ (campo de texto editável)        │ │
│ └──────────────────────────────────┘ │
│                                      │
│ [        Gerar e tocar        ]      │
│ Fase: Gerando…                       │
│                                      │
│ Última execução (exec 2)             │
│  carga: reutilizado                  │
│  geração: 5.68 s   áudio: 38.40 s    │
│  RTF: 0.15         memória: 210/265  │
│  primeiro áudio: 900 ms              │
│  taxa de amostragem: 22050 Hz        │
│                                      │
│ Combinação atual (execuções 2 a 4)   │
│  RTF médio: 0.15  pior caso: 0.17    │
│                                      │
│ Execuções                            │
│  1 (aquecimento)  rtf 0.21           │
│  2  rtf 0.15 ...                     │
└──────────────────────────────────────┘
```

- Seletor de voz: `ExposedDropdownMenuBox` com as 3 vozes.
- Threads: `SingleChoiceSegmentedButtonRow` ou três `RadioButton`, conforme a versão do Compose. **[a confirmar]**
- Mensagens de erro em um bloco de texto visível, com o caminho esperado quando faltar modelo.
- Os valores com ponto decimal na tela seguem a localidade do aparelho. O Logcat usa sempre ponto.

### Parágrafo de exemplo

586 caracteres, medidos, dentro da faixa de 550 a 650 (Requisito 2.3). Contém "HubWise Books" e "HubWise":

> O HubWise Books transforma os seus livros em audiobooks, direto no celular e sem precisar de internet. Basta abrir o HubWise, escolher uma voz e apertar o botão para ouvir a leitura. Neste teste, queremos saber se cada voz consegue falar mais rápido do que o tempo real, sem esquentar o aparelho nem gastar memória demais. Vamos medir quanto tempo o modelo leva para carregar, quanto tempo leva para gerar o áudio e quantos segundos de fala saem a cada segundo de processamento. Se tudo correr bem, o HubWise Books poderá ler capítulos inteiros enquanto você caminha, viaja ou descansa.

O texto fica em um recurso de string do app. Um teste unitário confere que o tamanho está entre 550 e 650 e que contém as duas entradas do dicionário.

## 11. Documentos de entrega

### README.md (Requisito 7)

Seções, em português e para iniciante:

1. O que é este spike e o que ele mede (inclui RTF, memória, primeiro áudio, taxa de amostragem).
2. Pré-requisitos (Android Studio, JDK incluso, SDK Platform e Build-Tools instalados pelo SDK Manager, espaço em disco, um celular `arm64-v8a`, cabo USB).
3. Baixar a biblioteca e os modelos (scripts e alternativa manual).
4. Abrir `android/spike-tts/` no Android Studio e esperar o Gradle Sync.
5. Preparar o celular (Opções do desenvolvedor, Depuração USB, autorizar o computador) e conferir com `adb devices`.
6. Instalar e abrir o app uma vez, para criar a pasta.
7. Copiar os modelos: Device Explorer (arrastar e soltar, passos numerados), e `adb push` como alternativa, com comandos de exemplo e `adb shell ls` para conferir. Avisos: Android 11+ e `Android/data`, e desinstalar apaga os modelos.
8. Rodar as medições: roteiro de 1 aquecimento e 3 medidas para cada uma das 9 combinações.
9. Ler os resultados na tela e no Logcat (filtro `tag:SpikeTTS`), com a explicação de cada campo.
10. Medir o tamanho dos modelos (MB) e do APK sem modelos.
11. Preencher o RESULTADOS.md.
12. Problemas comuns: aparelho não detectado, modelo ausente, falta de memória ao carregar o Kokoro, falha no Gradle Sync, voz não suportada pela versão do sherpa-onnx.

### RESULTADOS.md (Requisito 8)

- Seção **Aparelhos**: modelo, chipset, núcleos, RAM, versão do Android e data.
- Tabela de **desempenho** com as 9 linhas por aparelho. Colunas: Aparelho, Voz, Threads, Tempo de carga (s), RTF médio, RTF pior caso, Memória após carga / pico (MB), Primeiro áudio (ms), Observações. Células de medição vazias.
- Tabela de **tamanhos**: voz, tamanho do modelo (MB), taxa de amostragem (Hz), e uma linha com o tamanho do APK sem modelos (MB).
- Notas de método (aquecimento, 3 medidas, média, pior caso, velocidade 1.0), seção **Conclusão e recomendação** em branco e link para `LICENCAS.md`.
- O arquivo NÃO traz números inventados (Requisito 8.9).

### LICENCAS.md (Requisito 9)

Tabela: componente, versão, licença, origem, redistribuído no APK ou fora dele, status de confirmação. Itens: sherpa-onnx, onnxruntime, espeak-ng-data (e espeak-ng, conforme a seção 3), Piper faber, Piper cadu, Kokoro v1.0 e a voz `pm_santa`.

Fontes a consultar para cada item, e não a memória:

- arquivo `LICENSE` do repositório do sherpa-onnx e do onnxruntime na versão usada;
- arquivo `LICENSE` e `README`/cartão do modelo **dentro de cada pacote baixado** (o pacote do Kokoro traz um `LICENSE`);
- cartão do modelo e dataset de treino de cada voz Piper pt_BR (repositório `rhasspy/piper-voices`);
- licença e termos do modelo Kokoro-82M e das vozes.

O que o usuário informou (sherpa-onnx sob Apache 2.0) entra como "informado no pedido, a confirmar na fonte". Os demais itens começam como **não confirmados** e só mudam de status depois de consultados. O documento avisa que não é aconselhamento jurídico.

## 12. Estratégia de testes

| Nível | O que cobre | Como roda |
|-------|-------------|-----------|
| Unitário (JVM) | `PronunciationDictionary`, `RunMetrics`, `RunStats`, `ModelLocator`, tamanho do parágrafo de exemplo | `./gradlew testDebugUnitTest`, ou pelo Android Studio |
| Build | O projeto compila e gera o APK de debug | Android Studio, "Build > Build APK(s)" |
| Manual em aparelho | Os 3 modelos carregam, geram e tocam. Mensagens de erro com modelo ausente. Log com todos os campos. Dicionário aplicado (conferir o texto no log e ouvir) | Roteiro do README |

Os testes unitários não dependem do sherpa-onnx, porque `TtsEngine` é o único arquivo que o usa.

## 13. Verificação do build neste ambiente

Na máquina de desenvolvimento usada na elaboração desta spec:

- Não há `java`, `gradle` nem `ANDROID_HOME` configurados.
- Existe o Android Studio (com o JBR) e uma pasta do SDK que ainda está **sem** `platforms`, `build-tools` e `cmdline-tools`.

Consequência: um build completo exige que o SDK Platform e o Build-Tools sejam instalados, o que o Android Studio faz sob aceite de licenças do usuário. Opções:

1. **Recomendada:** o usuário abre o projeto no Android Studio, aceita as instalações do SDK pedidas, e roda o build. O relatório de entrega registra o resultado informado por ele.
2. Instalar os componentes do SDK por linha de comando. Isso baixa centenas de MB e exige aceite de licenças, e por isso só com autorização explícita.
3. Entregar sem build verificado, com a ressalva escrita no relatório.

Sem uma dessas verificações, o relatório NÃO afirmará que o projeto compila (Requisito 10.6).

## 14. Itens a confirmar na implementação

| # | Item | Seção |
|---|------|-------|
| 1 | Versão do sherpa-onnx a fixar. A v2.0.x dispensa o espeak-ng e pode não suportar as vozes pt-BR com os pacotes atuais | 3 |
| 2 | Como o AAR é obtido (URL exata, hash) e se há coordenada Maven | 2, 4 |
| 3 | O AAR traz as classes Kotlin da API ou é preciso copiar o `Tts.kt` | 4 |
| 4 | Campos exigidos de `OfflineTtsVitsModelConfig` e `OfflineTtsKokoroModelConfig` na versão escolhida | 7, 8.1 |
| 5 | Arquivos obrigatórios de cada pacote de modelo | 6.3 |
| 6 | Speaker ID 44 para `pm_santa` e idioma pt-br do Kokoro | 7 |
| 7 | Existência e semântica da geração com callback, e granularidade dos trechos | 8.1 |
| 8 | Que o callback não distorce o RTF (limiar de 5%) | 8.1 |
| 9 | Custo da amostragem de PSS e intervalo de 100 ms | 8.3 |
| 10 | `MODE_STATIC` do `AudioTrack` com áudios longos | 8.5 |
| 11 | Leitura sem permissão da pasta de `getExternalFilesDir` nos Android 8 a 14 | 5 |
| 12 | Versões de AGP, Gradle, Kotlin, Compose e compileSdk, conforme o Android Studio instalado | 5 |
| 13 | Ausência do `gradlew` e do `gradle-wrapper.jar` e o fluxo de build pelo Android Studio | 5 |
| 14 | Hash ou tamanho disponíveis na API do release para validar os downloads | 6.2 |
| 15 | Aceitar só scripts PowerShell | 4 |
| 16 | Componentes do Compose para o seletor de threads | 10 |

## 15. Rastreabilidade (requisito → componente)

| Requisito | Onde é atendido |
|-----------|-----------------|
| 1. Projeto Android | Seções 4 e 5 |
| 2. Tela de teste | Seções 8.7, 9 e 10 |
| 3. Medição e registro | Seções 8.1, 8.3, 8.4 e 9 |
| 4. 1, 2 e 4 threads | Seções 8.1, 8.7 e 10 |
| 5. Dicionário de pronúncia | Seção 8.2 |
| 6. Modelos fora do Git e do APK | Seções 6 e 8.6 |
| 7. README | Seção 11 |
| 8. RESULTADOS.md | Seção 11 |
| 9. LICENCAS.md | Seções 3 e 11 |
| 10. Qualidade e entrega | Seções 2, 5, 12 e 13 |
