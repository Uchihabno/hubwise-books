# Resultados do Spike TTS

Planilha para registrar as medições feitas com o app do spike. O passo a passo de como medir está no [README](README.md). As licenças estão em [LICENCAS.md](LICENCAS.md).

> As células de medição ficam vazias até a medição real num aparelho. Não preencha com estimativas.

## Método

- **Biblioteca:** sherpa-onnx v1.13.8 (com espeak-ng), AAR `sherpa-onnx-1.13.8.aar`.
- **Texto:** parágrafo de exemplo do app, com 586 caracteres e o dicionário de pronúncia aplicado.
- **Velocidade da fala:** fixa em 1,0 para todas as vozes.
- **Repetições:** para cada combinação de voz e threads, 1 execução de aquecimento (descartada) e depois 3 execuções medidas (execuções 2, 3 e 4).
- **RTF médio:** média aritmética do RTF das 3 execuções medidas.
- **RTF pior caso:** o maior RTF das 3 execuções medidas.
- **Tempo de carga:** o `carga_ms` da carga que antecede o aquecimento (linha `carga ...` do Logcat).
- **Memória:** `mem_mb` (PSS logo após a carga) / `mem_pico_mb` (maior PSS durante as 3 medidas, amostrado a cada 100 ms).
- **Primeiro áudio:** média do `primeiro_audio_ms` das 3 execuções medidas, ou "não suportado".
- Os valores de RTF, memória e primeiro áudio estão na linha `RESUMO` do Logcat, que aparece depois da execução 4.

## Aparelhos

| Aparelho | Modelo | Chipset | Núcleos | RAM (GB) | Android | Data do teste |
|----------|--------|---------|---------|----------|---------|---------------|
| Aparelho 1 | Xiaomi 2311DRK48I (POCO X6 Pro 5G, pelo código do modelo; a confirmar) | MediaTek Dimensity 8300-Ultra (a confirmar) | 8 (1+3 rápidos, 4 econômicos; a confirmar) | a confirmar | a confirmar | 24/11/2026 |

## Desempenho

Para cada aparelho novo, copie as 12 linhas abaixo e troque "Aparelho 1" pelo nome dele.

| Aparelho | Voz | Threads | Tempo de carga (s) | RTF médio | RTF pior caso | Memória após carga / pico (MB) | Primeiro áudio (ms) | Observações |
|----------|-----|---------|--------------------|-----------|---------------|--------------------------------|---------------------|-------------|
| Aparelho 1 | Piper faber | 1 | 2,01 | — | — | 220 / 441 (aquec.) | 3.989 (aquec.) | Só aquecimento: RTF 0,32. Voz aprovada na escuta. |
| Aparelho 1 | Piper faber | 2 | 2,00 a 2,27 | **0,21** | **0,33** | 215 / 433 | **1.104** | Medição completa (2: 0,14; 3: 0,33; 4: 0,16). Aquecimentos entre 0,16 e 0,24. **Escolhida.** |
| Aparelho 1 | Piper faber | 4 | 4,91 | — | — | 218 / 435 (aquec.) | 7.918 (aquec.) | Só aquecimento: RTF 0,31. Sem ganho sobre 2 threads. |
| Aparelho 1 | Piper cadu | 1 | — | — | — | — | — | Não medido: reprovado na escuta. |
| Aparelho 1 | Piper cadu | 2 | — | — | — | — | — | Não medido: reprovado na escuta. |
| Aparelho 1 | Piper cadu | 4 | — | — | — | — | — | Não medido: reprovado na escuta. |
| Aparelho 1 | Kokoro pm_santa | 1 | 3,64 | — | — | 301 / 578 (aquec.) | 46.258 (aquec.) | Só aquecimento: RTF 4,16. Voz aprovada na escuta. |
| Aparelho 1 | Kokoro pm_santa | 2 | — | — | — | — | — | Não medido: descartado pelos resultados com 1 e 4 threads. |
| Aparelho 1 | Kokoro pm_santa | 4 | 3,24 | — | — | 516 / 742 (aquec.) | 14.061 (aquec.) | Só aquecimento: RTF 4,07. Descartado. |
| Aparelho 1 | Kokoro pm_santa (int8) | 1 | 2,82 | — | — | 309 / 571 (aquec.) | 15.155 (aquec.) | Só aquecimento: RTF 1,87. Qualidade igual à do Kokoro normal, na escuta. |
| Aparelho 1 | Kokoro pm_santa (int8) | 2 | 2,71 a 2,78 | **1,57** | **1,77** | 322 / 740 | **12.371** | Medição completa (2: 1,55; 3: 1,40; 4: 1,77). Não alcança o tempo real. |
| Aparelho 1 | Kokoro pm_santa (int8) | 4 | 2,78 | — | — | 319 / 577 (aquec.) | 12.371 (aquec.) | Só aquecimento: RTF 3,20. Pior que com 2 threads. |

Use a coluna **Observações** para: qualidade da voz ao ouvir, pronúncia de "HubWise Books" ("Râb-uáiz búks"), aquecimento do aparelho, falhas ("não suportado nesta versão", falta de memória) e, no Kokoro int8, a comparação de qualidade com o Kokoro normal.

## Tamanhos

O tamanho de cada modelo é o da pasta inteira, incluindo `espeak-ng-data`, medido no computador depois da extração.

| Voz | Pasta | Tamanho do modelo (MB) | Taxa de amostragem (Hz) |
|-----|-------|------------------------|-------------------------|
| Piper faber | `piper-faber` | 77,4 | 22.050 (medido) |
| Piper cadu | `piper-cadu` | 77,2 | 22.050 (MODEL_CARD do pacote; confirmar no `sr_hz`) |
| Kokoro pm_santa | `kokoro-multi-lang-v1_0` | 382,7 | 24.000 (medido) |
| Kokoro pm_santa (int8) | `kokoro-int8-multi-lang-v1_0` | 181,1 | 24.000 (medido) |

| Item | Valor |
|------|-------|
| Tamanho do APK sem modelos (MB), `app-debug.apk` | 38,9 (40.780.931 bytes, build de conferência da revisão) |
| ABIs no APK | arm64-v8a |

Os modelos ficam fora do APK. Para estimar o custo de distribuição do produto, some o tamanho do APK ao dos modelos escolhidos.

## Conclusão e recomendação

**Resposta à pergunta do spike:** no aparelho testado, só o **Piper faber** gera áudio mais rápido que o tempo real. Os dois Kokoro geram, funcionam offline e soam bem, mas levam mais tempo para gerar do que a fala dura.

**Como ler o RTF:** é o tempo de geração dividido pela duração do áudio. Abaixo de 1, o app gera mais rápido do que fala e dá para ouvir sem pausas. Acima de 1, o áudio teria que parar para esperar a geração.

**Resultados principais (2 threads, 3 execuções medidas):**

| Voz | RTF médio | Pior caso | Primeiro áudio | Pico de memória | Veredito |
|-----|-----------|-----------|----------------|-----------------|----------|
| Piper faber | 0,21 | 0,33 | 1,1 s | 433 MB | Atende: gera ~5x mais rápido que a fala |
| Kokoro pm_santa (int8) | 1,57 | 1,77 | 12,4 s | 740 MB | Não atende em tempo real |

**O que os números mostram:**

1. **2 threads é o ponto ideal neste aparelho.** Com 4 threads nenhuma voz melhorou, e o Kokoro int8 piorou (RTF 3,20). A hipótese é que parte do trabalho cai nos núcleos econômicos do processador e que o aparelho aquece e reduz a velocidade.
2. **O Kokoro normal está descartado.** Ele foi o mais lento (RTF ~4) e teve o maior pico de memória (742 MB), sem ganho de qualidade sobre o int8 na escuta.
3. **O Kokoro int8 só serve com preparação antecipada.** Um capítulo de 30 minutos levaria uns 47 a 53 minutos para ficar pronto, gerado em segundo plano antes de ouvir.
4. **O Piper cadu foi reprovado na escuta** e não foi medido.
5. **Primeiro áudio:** o callback do sherpa-onnx entrega o áudio por frase. Frases longas atrasam o início. No produto, dividir o texto em trechos curtos reduz essa espera.

**Decisão do PO (24/11/2026):**

- **Opção A agora:** o produto (incremento A4b) usa o **Piper faber com 2 threads**, gerando e tocando na hora.
- **Opção B depois:** a "voz premium" com o **Kokoro pm_santa (int8)**, preparando o capítulo em segundo plano e avisando quando estiver pronto, vira um incremento de evolução depois do A8.

**Pendências registradas:**

- Confirmar modelo comercial, RAM e versão do Android do aparelho.
- Confirmar a licença do onnxruntime (esperada MIT), já anotada no LICENCAS.md.
- As medições valem para um aparelho. Antes da voz premium, medir também num aparelho intermediário.
