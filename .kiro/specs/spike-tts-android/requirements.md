# Documento de Requisitos: Spike TTS Android (HubWise Books)

## Introdução

O HubWise Books é um app Android de audiobooks que converte texto em voz, totalmente offline. Este spike é um app Android mínimo e descartável. O objetivo dele é medir se as vozes neurais escolhidas rodam bem em celulares reais, sem internet.

O spike responde a uma pergunta: "Cada voz gera áudio mais rápido que o tempo real, com um custo aceitável de carga, de tamanho de modelo e de tamanho de APK?"

Todo o código fica em `android/spike-tts/`, na branch `spike/tts-android`. O protótipo web na raiz do repositório não deve ser alterado. A única exceção autorizada são os documentos desta spec, que ficam em `.kiro/specs/spike-tts-android/`, na raiz.

### Acréscimos da revisão 3

| # | Acréscimo | Onde se aplica |
|---|-----------|----------------|
| 6 | Medir e registrar a memória do app (PSS, em MB) logo após carregar o modelo e o pico durante a geração. Campo `mem_mb` no log e coluna "Memória (MB)" no RESULTADOS.md. | Requisitos 3 e 8 |
| 7 | Medir o tempo até o primeiro áudio (`primeiro_audio_ms`) se a API oferecer geração com callback. Se não oferecer, registrar "não suportado", sem bloquear. | Requisitos 3 e 8 |
| 8 | Velocidade da fala fixa em 1.0 para todas as vozes. Registrar a taxa de amostragem (Hz) de cada modelo no RESULTADOS.md. | Requisitos 2, 3 e 8 |

### Acréscimos da revisão 4

| # | Acréscimo | Onde se aplica |
|---|-----------|----------------|
| 9 | Quarta voz no seletor: "Kokoro pm_santa (int8)". As 12 combinações (4 vozes × 1, 2 e 4 threads) entram no RESULTADOS.md. | Escopo e Requisitos 2, 4, 5, 6, 8 e 9 |
| 10 | Prioridade a uma versão 1.x do sherpa-onnx com espeak-ng-data, com a evidência registrada. Risco R1 (GPL-3.0) documentado no LICENCAS.md. | Requisito 9 e design, seção 3 |
| 11 | Scripts somente em PowerShell. Build feito pelo usuário no Android Studio. `applicationId` `com.hubwise.books.spiketts`. | Requisitos 6, 7 e 10 |

### Decisões da revisão (versão 2)

| # | Decisão | Onde se aplica |
|---|---------|----------------|
| 1 | A nota de licenças fica em `android/spike-tts/LICENCAS.md`, separada. | Requisito 9 |
| 2 | O dicionário de pronúncia NÃO diferencia maiúsculas de minúsculas. | Requisito 5 |
| 3 | Cada combinação roda 1 execução de aquecimento (descartada) e 3 medidas. Registra-se a média e o pior caso. | Requisitos 3, 7 e 8 |
| 4 | Os modelos ficam fora do APK, na pasta do app retornada por `getExternalFilesDir`. Mede-se o APK sem modelos e registra-se o tamanho de cada modelo à parte. | Requisitos 6, 7 e 8 |
| 5 | A spec fica em `.kiro/specs/` na raiz. Todo o código continua só em `android/spike-tts/`. | Escopo e Requisito 1 |

### Stack

- Kotlin e Jetpack Compose, com `minSdk 26`.
- Desenvolvimento no Android Studio.
- Biblioteca sherpa-onnx (Apache 2.0) para TTS offline.

### Vozes avaliadas

| # | Voz | Família | Observação |
|---|-----|---------|------------|
| 1 | Piper pt_BR "faber" (medium) | Piper / VITS | Release `tts-models` do k2-fsa/sherpa-onnx |
| 2 | Piper pt_BR "cadu" (medium) | Piper / VITS | Release `tts-models` do k2-fsa/sherpa-onnx |
| 3 | Kokoro multilíngue v1.0, voz `pm_santa`, idioma pt-br | Kokoro | Release `tts-models` do k2-fsa/sherpa-onnx |
| 4 | Kokoro multilíngue v1.0 **int8**, voz `pm_santa`, idioma pt-br | Kokoro (quantizado) | Pacote int8 da release `tts-models`. Mede se o modelo reduzido mantém a qualidade e cabe melhor no celular (risco R4). O nome do arquivo na listagem observada é `kokoro-int8-multi-lang-v1_0.tar.bz2`. |

### Glossário

- **RTF** (Real-Time Factor): tempo de geração ÷ duração do áudio gerado. RTF < 1 significa mais rápido que o tempo real.
- **Tempo de carga**: tempo para carregar o modelo na memória e deixá-lo pronto para gerar.
- **Tempo de geração**: tempo para converter o texto em amostras de áudio, sem contar a reprodução.
- **Dicionário de pronúncia**: substituições de texto aplicadas antes da síntese.
- **Spike**: experimento técnico curto e descartável, feito para reduzir incerteza.

## Escopo

**Dentro do escopo:** tela única de teste, medição de desempenho, dicionário de pronúncia, obtenção dos modelos fora do Git, README para iniciantes, planilha de resultados e nota de licenças.

**Fora do escopo:** telas do produto, design visual, persistência, leitura de PDF/EPUB, qualidade subjetiva da voz como critério automatizado, publicação na Play Store.

## Requisitos

### Requisito 1: Projeto Android do spike

**História de usuário:** Como desenvolvedor, quero um projeto Android mínimo em `android/spike-tts/`, para abrir no Android Studio e instalar no celular sem configuração extra de código.

#### Critérios de aceitação

1. O projeto DEVE ficar inteiramente dentro de `android/spike-tts/`.
2. O projeto DEVE usar Kotlin e Jetpack Compose.
3. O projeto DEVE declarar `minSdk 26`.
4. O projeto DEVE usar a biblioteca sherpa-onnx para a síntese de voz.
5. O projeto DEVE compilar um APK de debug instalável, sem erros, com o comando de build documentado no README.
6. O app DEVE funcionar sem permissão de internet. O manifesto NÃO DEVE declarar `INTERNET`.
7. Nenhum arquivo fora de `android/spike-tts/` DEVE ser criado, alterado ou removido, exceto os documentos desta spec em `.kiro/specs/spike-tts-android/`.

### Requisito 2: Tela de teste

**História de usuário:** Como desenvolvedor, quero uma tela única para escolher a voz, editar o texto e disparar a geração, para executar as medições de forma rápida.

#### Critérios de aceitação

1. O app DEVE ter uma única tela com um seletor de voz, um campo de texto e o botão "Gerar e tocar".
2. O seletor DEVE listar exatamente as 4 vozes avaliadas: "Piper faber", "Piper cadu", "Kokoro pm_santa" e "Kokoro pm_santa (int8)".
3. O campo de texto DEVE vir preenchido com um parágrafo de exemplo em português do Brasil, com cerca de 600 caracteres (faixa aceitável: 550 a 650).
4. O parágrafo de exemplo DEVE conter "HubWise Books" e "HubWise", para exercitar o dicionário de pronúncia.
5. O campo de texto DEVE ser editável.
6. A tela DEVE ter um seletor de threads com as opções 1, 2 e 4. A tela NÃO DEVE ter controle de velocidade, que fica fixa em 1.0 (Requisito 3.15).
7. QUANDO o usuário tocar em "Gerar e tocar", ENTÃO o app DEVE gerar o áudio com a voz e o número de threads selecionados e reproduzi-lo no alto-falante do aparelho.
8. ENQUANTO uma geração estiver em andamento, o app DEVE desabilitar o botão "Gerar e tocar" e indicar que está processando.
9. A geração e o carregamento do modelo NÃO DEVEM rodar na thread principal da interface. A interface não deve travar durante eles.
10. SE a geração falhar, ENTÃO o app DEVE mostrar uma mensagem de erro legível na tela e registrar a causa no Logcat, sem fechar.

### Requisito 3: Medição e registro de desempenho

**História de usuário:** Como desenvolvedor, quero ver e registrar as métricas de cada geração, para comparar vozes e números de threads com dados objetivos.

#### Critérios de aceitação

1. PARA CADA geração, o app DEVE medir e exibir na tela: tempo de carregamento do modelo, tempo de geração, duração do áudio gerado, RTF, memória (item 13) e tempo até o primeiro áudio (item 14).
2. O RTF DEVE ser calculado como tempo de geração ÷ duração do áudio gerado.
3. A duração do áudio DEVE ser calculada a partir do número de amostras e da taxa de amostragem retornados pelo motor, e NÃO pela duração da reprodução.
4. Os tempos DEVEM ser medidos com um relógio monotônico, como `SystemClock.elapsedRealtimeNanos` ou `System.nanoTime`, e exibidos em milissegundos ou segundos com 2 casas decimais.
5. O tempo de geração NÃO DEVE incluir o tempo de carregamento do modelo nem o de reprodução.
6. PARA CADA geração, o app DEVE escrever no Logcat uma linha com a tag `SpikeTTS`. Essa linha DEVE conter: voz, número de threads, número da execução, tempo de carga, tempo de geração, duração do áudio, RTF, memória, tempo até o primeiro áudio, taxa de amostragem e número de caracteres do texto.
7. O formato da linha de log DEVE ser estável e fácil de filtrar e copiar para a planilha. Exemplo: `voz=piper-faber threads=2 exec=2 carga_ms=1234 geracao_ms=5678 audio_s=38.40 rtf=0.15 mem_mb=210 mem_pico_mb=265 primeiro_audio_ms=900 sr_hz=22050 chars=598`. O campo `exec` é o número da execução desde que o modelo foi carregado (1 = aquecimento). Quando o primeiro áudio não for suportado, o campo DEVE aparecer como `primeiro_audio_ms=nao_suportado`.
8. QUANDO o modelo já estiver carregado com a mesma voz e o mesmo número de threads, ENTÃO o app DEVE reutilizá-lo. Nesse caso, o tempo de carga DEVE ser exibido e registrado como "reutilizado" (e NÃO como 0), sem induzir a erro.
9. QUANDO a voz ou o número de threads mudar, ENTÃO o app DEVE liberar o modelo anterior e carregar o novo, medindo o tempo de carga. A execução seguinte é a execução 1 (aquecimento).
10. O protocolo de medição de cada combinação de voz e threads DEVE ser: 1 execução de aquecimento, que é descartada, seguida de 3 execuções medidas. O app DEVE mostrar na tela o número da execução (`exec`) e indicar que a execução 1 é aquecimento.
11. Para cada combinação, DEVE-SE registrar em RESULTADOS.md a **média** e o **pior caso** (maior RTF das 3 execuções medidas). O app PODE calcular e exibir esses valores, e o README DEVE explicar como calculá-los à mão a partir do Logcat.
12. Esta é uma definição de medição, e o spike NÃO DEVE definir um valor "aprovado" de RTF no código. Os critérios de decisão ficam em RESULTADOS.md (Requisito 8).
13. **Memória.** O app DEVE medir o PSS total do próprio processo, em MB, incluindo a memória nativa, por exemplo com `Debug.getMemoryInfo` ou `ActivityManager.getProcessMemoryInfo`:
    1. `mem_mb`: PSS logo após carregar o modelo, antes da geração.
    2. `mem_pico_mb`: maior PSS observado durante a geração.
    3. O pico DEVE ser obtido por amostragem periódica durante a geração. O intervalo de amostragem DEVE ser documentado, e o README DEVE avisar que a amostragem pode subestimar um pico mais curto que o intervalo.
    4. QUANDO o modelo for reutilizado, `mem_mb` DEVE ser a medição feita na carga original, ou DEVE ser marcado como "reutilizado". O comportamento exato fica para o design.
    5. A medição de memória NÃO DEVE alterar de forma relevante o tempo de geração. A amostragem DEVE rodar fora da thread que gera o áudio.
14. **Tempo até o primeiro áudio.**
    1. SE a versão escolhida do sherpa-onnx oferecer geração com callback, com o áudio entregue em partes, ENTÃO o app DEVE medir o tempo entre o toque em "Gerar e tocar" e a chegada da primeira parte de áudio, e registrá-lo como `primeiro_audio_ms`.
    2. SE a versão escolhida NÃO oferecer essa geração, ENTÃO o app DEVE exibir e registrar `primeiro_audio_ms=nao_suportado`. Isso NÃO é bloqueante para o spike.
    3. O tempo DEVE ser contado a partir do toque, e portanto inclui a aplicação do dicionário. QUANDO o toque também disparar a carga do modelo, o tempo de carga estará incluído. O README e o RESULTADOS.md DEVEM orientar a comparar o `primeiro_audio_ms` das execuções medidas (exec 2 a 4), nas quais o modelo já está carregado.
    4. Se o callback for usado para gerar o áudio medido, o RTF e o tempo de geração DEVEM vir dessa mesma chamada. O design DEVE definir como verificar que o uso do callback não distorce o RTF. A forma exata fica "a confirmar na implementação".
15. **Velocidade fixa.** O app DEVE gerar o áudio com velocidade 1.0 para as 4 vozes. A velocidade NÃO DEVE ser configurável na tela.
16. **Taxa de amostragem.** O app DEVE ler a taxa de amostragem (Hz) de cada modelo carregado, exibi-la na tela e registrá-la no log (`sr_hz`). A duração do áudio (item 3) DEVE usar essa taxa.

### Requisito 4: Teste com 1, 2 e 4 threads

**História de usuário:** Como desenvolvedor, quero repetir cada medição com 1, 2 e 4 threads, para entender o ganho de desempenho com mais núcleos.

#### Critérios de aceitação

1. O app DEVE permitir gerar com 1, 2 e 4 threads para cada uma das 4 vozes, o que dá 12 combinações.
2. O número de threads escolhido DEVE ser aplicado de fato na configuração do motor de inferência ao carregar o modelo.
3. O número de threads DEVE aparecer na tela de resultados e no log de cada geração.
4. O README DEVE orientar a registrar o número de núcleos do aparelho em RESULTADOS.md, para que se interprete que 4 threads em um aparelho de 4 núcleos disputa recursos com o sistema.

### Requisito 5: Dicionário de pronúncia

**História de usuário:** Como desenvolvedor, quero que o nome do produto seja pronunciado de forma correta em português, para que os testes reflitam o uso real.

#### Critérios de aceitação

1. ANTES de enviar o texto ao motor de síntese, o app DEVE aplicar este dicionário, nesta ordem de prioridade:
   - "HubWise Books" → "Râb-uáiz búks"
   - "HubWise" → "Râb-uáiz"
2. A substituição mais longa ("HubWise Books") DEVE ser aplicada antes da mais curta ("HubWise"), para que a entrada longa não seja quebrada pela curta.
3. A substituição NÃO DEVE diferenciar maiúsculas de minúsculas. "hubwise books", "HUBWISE" e "HubWise" DEVEM ser substituídos. O texto de substituição é sempre o do dicionário, exatamente como escrito, independentemente da caixa original.
4. A substituição DEVE ocorrer em todas as ocorrências no texto, e não só na primeira.
5. O dicionário DEVE valer para as 4 vozes.
6. O texto exibido no campo de edição NÃO DEVE ser alterado. A substituição vale apenas para o texto enviado ao motor.
7. O app DEVE registrar no Logcat o texto efetivamente enviado ao motor, ou um trecho dele, para permitir conferir a aplicação do dicionário.
8. O dicionário DEVE ficar definido em um único local do código, em formato de dados e não espalhado em condicionais, para facilitar ajustes.
9. A lógica de substituição DEVE ter teste unitário, com ao menos estes casos: ocorrência de "HubWise Books", ocorrência isolada de "HubWise", ambas no mesmo texto, múltiplas ocorrências, texto sem ocorrência e variações de caixa ("hubwise books", "HUBWISE", "hUbWiSe").

**Observações:**

- "HubWise Books" é casado com um único espaço entre as palavras. Espaços duplos, quebras de linha ou outras variações de espaçamento ficam fora do casamento, a menos que você decida o contrário.
- A grafia fonética ("Râb-uáiz búks") com acentos e hífen pode ser lida de forma diferente em cada voz. Isso é um resultado a observar nos testes de escuta, e não um critério de aceitação automático.

### Requisito 6: Obtenção dos modelos (fora do Git)

**História de usuário:** Como desenvolvedor, quero obter os modelos por script ou por instruções claras, sem versioná-los, para manter o repositório leve.

#### Critérios de aceitação

1. Os arquivos de modelo NÃO DEVEM ser versionados no Git.
2. O `.gitignore` do projeto, dentro de `android/spike-tts/`, DEVE ignorar todos os arquivos de modelo e de dados associados, incluindo no mínimo `*.onnx`, `*.bin`, `*.tar.bz2`, as pastas de modelos baixados e os dados auxiliares de cada voz.
3. Os modelos NÃO DEVEM ser empacotados no APK. O app DEVE ler cada modelo da pasta específica do app no armazenamento externo, obtida com `getExternalFilesDir` (caminho típico: `/sdcard/Android/data/<applicationId>/files/`). O `applicationId` e a estrutura de subpastas por voz ficam para o design.
4. O app DEVE criar essa pasta ao iniciar, se ela não existir, e DEVE mostrar na tela o caminho completo dela, para o usuário saber onde copiar os modelos.
5. O app NÃO DEVE exigir permissão de armazenamento para ler essa pasta. Em `minSdk 26`, a pasta específica do app dispensa permissão em todas as versões suportadas, e isso DEVE ser confirmado na implementação.
6. O projeto DEVE oferecer um script de download para o computador do desenvolvedor, que baixe os 4 pacotes de modelo da release `tts-models` do projeto k2-fsa/sherpa-onnx, extraia cada um e deixe a estrutura pronta para copiar, em uma pasta local ignorada pelo Git (por exemplo `android/spike-tts/modelos/`).
7. O script DEVE ser idempotente. Se o modelo já existir, não baixa de novo.
8. O script DEVE informar claramente falha de rede ou arquivo corrompido, sem deixar um download parcial parecendo válido.
9. O README DEVE explicar, como alternativa manual ao script, de onde baixar cada modelo e como extrair.
10. SE um modelo selecionado não estiver presente na pasta do app, ENTÃO o app DEVE mostrar uma mensagem clara dizendo qual modelo falta e em qual caminho ele era esperado, em vez de fechar.
11. SE o modelo estiver incompleto (faltar algum arquivo necessário), ENTÃO o app DEVE listar o(s) arquivo(s) que faltam.
12. O download dos modelos, e das bibliotecas que não vierem de repositório Maven, ocorre somente fora do app, no computador do desenvolvedor. O app em si NÃO DEVE baixar nada.
13. O script DEVE fixar os nomes exatos dos arquivos baixados. Os nomes e tamanhos reais ficam registrados no design e em RESULTADOS.md.
14. Como os modelos ficam fora do APK, o tamanho do APK NÃO inclui os modelos. O tamanho de cada modelo é medido e registrado à parte (Requisito 8).

### Requisito 7: README em português para iniciantes

**História de usuário:** Como pessoa iniciante em Android, quero um passo a passo claro, para rodar o spike e ler os resultados sem ajuda.

#### Critérios de aceitação

1. O README DEVE estar em `android/spike-tts/README.md` e em português do Brasil.
2. O README DEVE explicar, para um iniciante: o que é o spike e o que ele mede.
3. O README DEVE listar os pré-requisitos: versão do Android Studio, JDK, componentes do Android SDK necessários e espaço em disco aproximado.
4. O README DEVE explicar como abrir o projeto no Android Studio. Isso inclui abrir a pasta `android/spike-tts/`, e não a raiz do repositório, e esperar o Gradle Sync.
5. O README DEVE explicar como baixar os modelos no computador (Requisito 6) e que eles NÃO vão dentro do APK.
5a. O README DEVE explicar, para iniciante, como copiar os modelos para o aparelho pelo **Device Explorer do Android Studio** (arrastar e soltar a pasta de cada modelo para a pasta do app), com passos numerados: abrir o Device Explorer, escolher o aparelho, navegar até `/sdcard/Android/data/<applicationId>/files/`, arrastar as pastas. O README DEVE avisar que o app precisa ter sido aberto ao menos uma vez para a pasta existir.
5b. O README DEVE oferecer o `adb push` como alternativa, com o comando completo e um exemplo para cada modelo, e DEVE explicar como conferir a cópia (por exemplo com `adb shell ls`).
5c. O README DEVE avisar que, no Android 11 ou superior, o gerenciador de arquivos do próprio aparelho pode não mostrar a pasta `Android/data`, e que por isso se usa o Device Explorer ou o `adb`.
5d. O README DEVE avisar que desinstalar o app apaga a pasta e os modelos copiados.
6. O README DEVE explicar como ativar as "Opções do desenvolvedor" e a "Depuração USB" no celular, e como autorizar o computador.
7. O README DEVE explicar como instalar o app via USB, tanto pelo botão Run do Android Studio quanto, como alternativa, por `adb install`.
8. O README DEVE explicar como verificar que o aparelho foi detectado, com `adb devices` ou com o seletor de dispositivos do Android Studio.
9. O README DEVE explicar como ler os resultados na tela e no Logcat, incluindo como filtrar pela tag `SpikeTTS` e como interpretar cada campo, com ênfase em tempo de carga, tempo de geração, duração do áudio e RTF.
10. O README DEVE explicar o que significa RTF e como interpretar o valor (RTF < 1 é mais rápido que o tempo real), incluindo um exemplo numérico.
10a. O README DEVE explicar `mem_mb`, `mem_pico_mb` (o que é PSS e por que é a medida usada), `primeiro_audio_ms` (inclusive o valor `nao_suportado`) e `sr_hz`.
11. O README DEVE incluir um roteiro de medição: para cada voz e cada contagem de threads, fazer 1 execução de aquecimento (descartada) e 3 execuções medidas, e anotar em RESULTADOS.md a média e o pior caso (Requisito 3.10 e 3.11).
12. O README DEVE incluir uma seção de problemas comuns, no mínimo: aparelho não detectado, modelo ausente, falta de memória ao carregar o modelo grande e falha no Gradle Sync.
13. O README DEVE indicar como medir o tamanho do APK **sem modelos** e o tamanho de cada modelo em MB (soma de todos os arquivos da pasta do modelo).

### Requisito 8: Planilha de resultados (RESULTADOS.md)

**História de usuário:** Como responsável pela decisão de produto, quero uma tabela padronizada, para comparar vozes e aparelhos e decidir com dados.

#### Critérios de aceitação

1. O projeto DEVE conter `android/spike-tts/RESULTADOS.md`, em português do Brasil.
2. O arquivo DEVE conter uma tabela de desempenho em Markdown com no mínimo estas colunas: **Aparelho**, **Voz**, **Threads**, **Tempo de carga**, **RTF médio (3 medidas)**, **RTF pior caso (3 medidas)**, **Memória (MB)**, **Primeiro áudio (ms)** e **Observações**.
2b. A coluna **Memória (MB)** DEVE registrar os dois valores de cada combinação: PSS após a carga (`mem_mb`) e pico durante a geração (`mem_pico_mb`, o maior das 3 medidas). A coluna **Primeiro áudio (ms)** DEVE registrar a média das 3 medidas, ou "não suportado".
2a. O arquivo DEVE conter uma tabela de tamanhos, separada da de desempenho, com: **Tamanho de cada modelo (MB)**, **Taxa de amostragem (Hz)** (um valor por voz) e **Tamanho do APK sem modelos (MB)**. O tamanho do APK é único para o spike, e não por linha de desempenho. O arquivo DEVE informar que a velocidade da fala foi fixada em 1.0.
3. A tabela de desempenho DEVE vir pré-estruturada com as linhas das 12 combinações (4 vozes × 1, 2 e 4 threads) por aparelho, e células vazias a preencher.
4. O arquivo DEVE ter uma seção para identificar cada aparelho testado: modelo, chipset, número de núcleos, RAM e versão do Android.
5. O arquivo DEVE indicar a unidade de cada coluna (por exemplo, "s" ou "ms" para tempo, e "MB" para tamanho).
6. O arquivo DEVE explicar como cada valor foi obtido: 1 execução de aquecimento descartada, 3 execuções medidas, média aritmética e pior caso (maior RTF das 3). O tempo de carga é o da carga que precede o aquecimento. O arquivo DEVE apontar para o README.
7. A coluna de observações DEVE servir para notas sobre a qualidade da escuta, a pronúncia do dicionário e o aquecimento do aparelho.
8. O arquivo DEVE ter uma seção em branco "Conclusão e recomendação", para o desenvolvedor registrar qual voz seguir.
9. As células de medição NÃO DEVEM ser preenchidas com valores inventados ou estimados. Elas ficam vazias até a medição real em um aparelho.

### Requisito 9: Nota de licenças

**História de usuário:** Como responsável pelo produto, quero saber a licença de cada componente usado, para avaliar o risco de distribuir o app.

#### Critérios de aceitação

1. O projeto DEVE conter uma nota de licenças em português do Brasil, em arquivo separado: `android/spike-tts/LICENCAS.md`. O `RESULTADOS.md` e o README DEVEM apontar para ele.
2. A nota DEVE listar, para cada componente: nome, versão usada, licença (identificador SPDX, quando existir), origem (URL) e se o componente é redistribuído dentro do APK.
3. A nota DEVE cobrir no mínimo: sherpa-onnx, onnxruntime, espeak-ng, espeak-ng-data, o modelo Piper pt_BR faber, o modelo Piper pt_BR cadu, o modelo Kokoro multilíngue v1.0 com a voz pm_santa e o pacote Kokoro int8 (a confirmar se tem a mesma licença do modelo original).
4. A nota DEVE cobrir, quando aplicável, os dados de treino e as bases das vozes. Por exemplo, a licença do dataset usado para treinar cada voz Piper pode ser mais restritiva que a do código.
5. As licenças DEVEM ser confirmadas na fonte (arquivo de licença do modelo, cartão do modelo ou repositório), e NÃO por memória. QUANDO não for possível confirmar, ENTÃO a nota DEVE marcar o item como "não confirmado" e indicar o que falta verificar.
6. A nota DEVE destacar qualquer restrição relevante para uso comercial ou redistribuição: atribuição obrigatória, copyleft, limitação de uso comercial ou termos do dataset.
7. A nota DEVE avisar que não é aconselhamento jurídico.

8. **Risco R1: espeak-ng (GPL-3.0).** As vozes foram aprovadas com fonemização pelo espeak-ng (Kokoro via `espeakng_loader`, Piper com espeak-ng embutido). Por isso o spike usa uma versão 1.x do sherpa-onnx que ainda usa o espeak-ng-data (design, seção 3). A nota DEVE ter uma seção própria "Risco R1: espeak-ng" com: a licença (GPL-3.0, a confirmar na fonte), onde o componente aparece (biblioteca nativa, pasta de dados dos modelos, ou ambos), se é redistribuído dentro do APK, a versão do sherpa-onnx escolhida e o motivo, o efeito possível sobre o produto (a avaliar com apoio jurídico, sem conclusão no documento) e alternativas a estudar fora do spike.
9. SE a versão escolhida do sherpa-onnx deixar de usar o espeak-ng, ENTÃO a nota DEVE registrar que ele não é usado ou não é redistribuído, em vez de omiti-lo.

### Requisito 10: Qualidade, reprodutibilidade e entrega

**História de usuário:** Como desenvolvedor, quero uma entrega verificável e fácil de reproduzir, para confiar nos números.

#### Critérios de aceitação

1. As versões das dependências (sherpa-onnx, Gradle, plugin Android, Kotlin, Compose) DEVEM ficar fixadas, sem versões dinâmicas.
2. O projeto NÃO DEVE conter segredos, chaves ou caminhos absolutos da máquina do autor. O `local.properties` fica no `.gitignore`.
3. Os artefatos de build (`build/`, `.gradle/`, `*.apk`) DEVEM ficar no `.gitignore`.
4. O código DEVE ser mínimo e legível. Como o spike é descartável, ele NÃO DEVE incluir camadas de arquitetura, injeção de dependência ou persistência.
5. O app DEVE rodar em ao menos um aparelho físico real com ABI `arm64-v8a`. O emulador x86 NÃO É válido para medir desempenho, e o README DEVE avisar isso.
6. O entregável "Projeto compilando" DEVE ser verificado com um build real. O resultado da compilação (sucesso ou falha, com a versão das ferramentas) DEVE ser informado no relatório de entrega, e não presumido.
7. O trabalho DEVE ser feito na branch `spike/tts-android`.

## Premissas e riscos conhecidos

| # | Premissa ou risco | Impacto |
|---|-------------------|---------|
| 1 | O Kokoro multilíngue v1.0 é anunciado pelo sherpa-onnx com suporte oficial a inglês e chinês. O português (pt-br) pode ter suporte parcial ou depender de configuração específica. | A voz 3 pode soar incorreta ou falhar. O spike deve registrar isso como resultado, e não esconder. |
| 2 | O modelo Kokoro (cerca de 300 MB sem quantização) é bem maior que os Piper medium. | Pesa no tempo de carga e no uso de memória. Como os modelos ficam fora do APK, o tamanho do APK medido NÃO reflete o custo de distribuição do produto. O tamanho dos modelos deve ser lido junto com ele. |
| 3 | **R1.** O espeak-ng mudou entre versões do sherpa-onnx (a 2.x não o usa) e é GPL-3.0. O spike prioriza uma versão 1.x com espeak-ng-data (Requisito 9.8). | Afeta a pronúncia, o tamanho dos modelos, a nota de licenças e, no produto, a distribuição do app. |
| 4 | Os nomes de classes e parâmetros de configuração do sherpa-onnx variam entre versões. | Ficam para o design, marcados como "a confirmar na implementação". |
| 5 | A medição depende do aparelho, da temperatura e da carga do sistema. | Os resultados só valem para o aparelho listado. Por isso o RESULTADOS.md exige a identificação dele. |
| 6 | O ambiente de desenvolvimento pode não ter JDK, Android SDK ou Gradle instalados. | A verificação de build (Requisito 10.6) pode exigir a instalação feita pelo Android Studio. |

## Itens deixados para o design

Não precisam de decisão agora. Serão propostos no design:

1. `applicationId` do app e estrutura de subpastas de cada voz em `getExternalFilesDir`.
2. Se o app calcula e exibe a média e o pior caso das 3 execuções medidas, ou se isso é feito à mão a partir do Logcat (inclui o intervalo de amostragem da memória, Requisito 3.13).
3. Como carregar a biblioteca sherpa-onnx no projeto (AAR local, baixado por script, ou outra forma) e a versão exata. Os nomes de classes e parâmetros de configuração do VITS/Piper e do Kokoro ficam "a confirmar na implementação".
4. Como o app reproduz o áudio gerado (por exemplo `AudioTrack`).
