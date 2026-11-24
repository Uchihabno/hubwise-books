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
| Aparelho 1 | | | | | | |

## Desempenho

Para cada aparelho novo, copie as 12 linhas abaixo e troque "Aparelho 1" pelo nome dele.

| Aparelho | Voz | Threads | Tempo de carga (s) | RTF médio | RTF pior caso | Memória após carga / pico (MB) | Primeiro áudio (ms) | Observações |
|----------|-----|---------|--------------------|-----------|---------------|--------------------------------|---------------------|-------------|
| Aparelho 1 | Piper faber | 1 | | | | | | |
| Aparelho 1 | Piper faber | 2 | | | | | | |
| Aparelho 1 | Piper faber | 4 | | | | | | |
| Aparelho 1 | Piper cadu | 1 | | | | | | |
| Aparelho 1 | Piper cadu | 2 | | | | | | |
| Aparelho 1 | Piper cadu | 4 | | | | | | |
| Aparelho 1 | Kokoro pm_santa | 1 | | | | | | |
| Aparelho 1 | Kokoro pm_santa | 2 | | | | | | |
| Aparelho 1 | Kokoro pm_santa | 4 | | | | | | |
| Aparelho 1 | Kokoro pm_santa (int8) | 1 | | | | | | |
| Aparelho 1 | Kokoro pm_santa (int8) | 2 | | | | | | |
| Aparelho 1 | Kokoro pm_santa (int8) | 4 | | | | | | |

Use a coluna **Observações** para: qualidade da voz ao ouvir, pronúncia de "HubWise Books" ("Râb-uáiz búks"), aquecimento do aparelho, falhas ("não suportado nesta versão", falta de memória) e, no Kokoro int8, a comparação de qualidade com o Kokoro normal.

## Tamanhos

O tamanho de cada modelo é o da pasta inteira, incluindo `espeak-ng-data`, medido no computador depois da extração.

| Voz | Pasta | Tamanho do modelo (MB) | Taxa de amostragem (Hz) |
|-----|-------|------------------------|-------------------------|
| Piper faber | `piper-faber` | 77,4 | 22.050 (MODEL_CARD do pacote; confirmar no `sr_hz`) |
| Piper cadu | `piper-cadu` | 77,2 | 22.050 (MODEL_CARD do pacote; confirmar no `sr_hz`) |
| Kokoro pm_santa | `kokoro-multi-lang-v1_0` | 382,7 | |
| Kokoro pm_santa (int8) | `kokoro-int8-multi-lang-v1_0` | 181,1 | |

| Item | Valor |
|------|-------|
| Tamanho do APK sem modelos (MB), `app-debug.apk` | |
| ABIs no APK | arm64-v8a |

Os modelos ficam fora do APK. Para estimar o custo de distribuição do produto, some o tamanho do APK ao dos modelos escolhidos.

## Conclusão e recomendação

<!-- Preencher depois das medições: qual voz seguir, com quantas threads, e por quê. -->
