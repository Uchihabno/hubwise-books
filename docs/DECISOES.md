# Registro de decisões — HubWise Books (protótipo)

Formato: decisão · motivo · consequência. Atualizado a cada incremento.

## Produto (aprovadas pelo Bruno em 23/11/2026)

| # | Decisão | Motivo |
|---|---|---|
| P1 | Nome **HubWise Books** (não "AudioBook") | Marca oficial do ecossistema HubWise |
| P2 | Splash: "Conhecimento que acompanha você." · "Seus livros, no seu ritmo." no onboarding e na Home | Slogan institucional na abertura; frase de produto nas telas de uso |
| P3 | Prévia de voz com Web Speech API + fallback visual, sempre identificada como demonstração | Gratuita, local e sem API paga; não pode sugerir geração real de áudio |
| P4 | *Memórias Póstumas de Brás Cubas* no lugar de *O Pequeno Príncipe* | Os direitos do Pequeno Príncipe variam por país; priorizar domínio público |
| P5 | 4 incrementos, cada um com revisão e aprovação antes do próximo | Entregas pequenas e validáveis |
| P6 | Plataforma-alvo Android, mesmo com referências visuais em iOS | O app final é Android (Kotlin + Compose) |
| P7 | Vozes do produto: **Santa** (Kokoro), **Faber** e **Cadu** (Piper) — vozes neurais abertas que rodam no aparelho, offline e sem custo por caractere (escolhidas pelo Bruno em 23/11/2026, ouvindo amostras) | As vozes do navegador soavam robóticas e variavam por aparelho; mantém a P3 (gratuito e local) com qualidade de narrador. Ponto aberto: as 3 são masculinas; nenhuma voz feminina aberta em pt-BR agradou |

## Técnica — Incremento 1

| # | Decisão | Motivo | Equivalente no Android |
|---|---|---|---|
| T1 | Vite + React 19 + TypeScript, build em **arquivo único** | Publicação como página interativa, sem servidor | — |
| T2 | Estado global com **Context + useReducer** (sem Redux/Zustand) | Uma dependência a menos; fluxo de dados em uma direção só, fácil de seguir | ViewModel + StateFlow |
| T3 | Navegação própria (abas + pilha) em vez de React Router | A página publicada só aceita âncoras simples na URL; mesmo modelo do Navigation Compose | Navigation Compose |
| T4 | **Persistência por evento**: cada ação declara `immediate`, `debounced` (700 ms) ou `none`; só grava se o conteúdo mudou; grava o pendente ao minimizar/fechar | Pedido de evitar gravações excessivas; o "tick" do player (Inc. 4) não grava a cada segundo | DataStore + Room |
| T5 | Armazenamento testado na abertura; se falhar, o app segue **em memória** e avisa no Perfil | Navegação privada ou iframe podem bloquear o localStorage | — |
| T6 | Dado salvo é validado e versionado (`hwb:v1`); inválido é descartado | Evita quebrar o app com dado corrompido ou de versão antiga | Migrações do Room |
| T7 | Voz: vigia de 1,5 s — se o navegador aceitar a fala mas ficar mudo, troca para prévia simulada | Alguns navegadores têm a API, mas sem vozes | TextToSpeech.onInit |
| T8 | Cor de marca #7778F5 para destaques; **#5F60E8 no fundo de botões** com texto branco | Branco sobre #7778F5 tem contraste 3,6:1 (abaixo do AA 4,5:1); #5F60E8 tem 4,9:1 | ColorScheme.primary / primaryContainer |
| T9 | Capas geradas por código (cor + motivo gráfico) | Sem imagens de terceiros; visual consistente | Composable de capa provisória |
| T10 | Diálogos e sheets próprios (não `confirm()`/`alert()`) | O navegador bloqueia os nativos na página publicada; visual de app | AlertDialog / ModalBottomSheet |
| T11 | Overlays renderizados dentro da tela do celular (portal) e fechados primeiro pelo "voltar" | Comportamento igual ao Android | BackHandler |
| T12 | Montserrat embutida no arquivo (não carregada do Google Fonts) | Funciona offline e sem depender de rede | res/font |
| T13 | Acessibilidade: alvos ≥ 44 px, foco visível, `role`/`aria` em sliders, switches e diálogos, respeito a "reduzir movimento" | Requisito de qualidade do briefing | contentDescription, semantics |
| T14 | Telas das abas ainda não construídas mostram o que vem e em qual incremento, sem botões sem ação | Briefing proíbe botões decorativos | — |

## Técnica — Incremento 1.1 (correções da revisão de 23/11/2026)

| # | Decisão | Motivo | Equivalente no Android |
|---|---|---|---|
| T15 | Dado salvo validado **campo a campo** (`state/validate.ts`): livro inválido é descartado, preferência inválida volta ao padrão, posição fora do livro volta ao início | Achado B1: dado com conteúdo errado deixava a tela branca ou sem cores | Conversores e migrações do Room |
| T16 | `switch (version)` em `deserialize` como ponto de migração | Quando o formato mudar para v2, o dado antigo será convertido em vez de descartado | `Migration(1, 2)` do Room |
| T17 | Rede de segurança na raiz (`ErrorBoundary`) com "Tentar de novo" e "Restaurar dados"; cores fixas | Nenhum erro de tela vira página em branco; funciona mesmo com tema quebrado | Estado de erro no ViewModel |
| T18 | Overlays prendem o foco (Tab circula no painel) e deixam a tela de trás `inert` | Achado I1: teclado e leitor de tela vazavam para trás do diálogo | `Dialog` do Compose já faz isso |
| T19 | Overlay registrado no "voltar" uma vez por abertura (função de fechar guardada em ref) | Achado I2: redesenho mudava a ordem e o voltar podia fechar o overlay errado | `BackHandler` aninhado |
| T20 | Moldura e tela cheia com a mesma estrutura; moldura só com mouse, largura > 520 e altura > 560 | Achado I3: girar o celular reiniciava navegação e onboarding | Mudança de configuração preservada pelo ViewModel |
| T21 | `--error-fill` (#C93C3C / #C73A3A) em botões de perigo; `--text-3` #8F98AB; etiqueta de incremento em `--accent` | Achado I4: três contrastes abaixo de 4,5:1 | `ColorScheme.error` / `errorContainer` |
| T22 | Área de toque mínima de 44 px por camada invisível (`::before`), sem mudar o visual | Achado I5 | `minimumInteractiveComponentSize()` |
| T23 | Aviso (toast) some ao trocar de tela, salvo se criado junto com a navegação (< 300 ms) | Aviso antigo cobria a tela nova | `SnackbarHostState` por tela |
| T24 | "Voltar" invisível no 1º slide do onboarding (ocupa o lugar) e foco levado ao "Começar agora" no último | Tela mais limpa; foco não se perde | — |

Itens menores ainda abertos (entram nos incrementos que usam essas telas): M2 prévia sem motor de voz termina rápido, M3 status de voz não reage a `voiceschanged`, M4 falha de gravação por cota sem aviso, M8 key da tela de detalhes, M9 duas abas sem sincronizar, M10 voltar físico do navegador sai da página.

## Técnica — Voz da prévia (23/11/2026, após teste do Bruno)

| # | Decisão | Motivo | Equivalente no Android |
|---|---|---|---|
| T25 | Vozes do aparelho ordenadas por qualidade: neurais/naturais ("Natural", "Online", "Neural", "Enhanced") e Google primeiro; sintetizadores antigos ("Desktop", "eSpeak", "compact") por último | O app usava a primeira voz da lista, muitas vezes a mais robótica | Escolha entre `tts.voices` por `quality` e `isNetworkConnectionRequired` |
| T26 | Tom (pitch) sempre 1,0; os 4 perfis usam vozes **diferentes** do aparelho quando existem (feminina, masculina, 2ª feminina para "suave", melhor voz para "narrativa") e variam só o ritmo | Mudar o tom da mesma voz para imitar outra distorcia o som | `Voice` distinto por perfil |
| T27 | Perfil mostra a melhor voz encontrada, a qualidade (natural/básica) e como obter vozes melhores; a prévia mostra qual voz tocou | Transparência: a qualidade depende do aparelho, não do app | Tela de configuração de voz |

## Técnica — Vozes neurais na prévia (23/11/2026)

| # | Decisão | Motivo | Equivalente no Android |
|---|---|---|---|
| T28 | Catálogo de vozes = Santa, Faber, Cadu (`data/voices.ts`); ids antigos salvos caem no padrão (Santa) pela validação | Escolha do PO (P7) | Mesmo catálogo |
| T29 | Prévia toca amostra MP3 gravada com o próprio motor (`assets/voices`, ~35 kB cada, embutida no arquivo único); velocidade via `playbackRate` sem mudar o tom | O navegador não roda os modelos neurais de forma leve; a amostra garante que o protótipo soa como o app | Motor sherpa-onnx gerando a frase de exemplo na hora |
| T30 | Amostras reproduzíveis por `scripts/gerar-amostras-voz.py` (Kokoro-onnx + Piper) | Trocar texto ou voz sem depender de ninguém | — |
| T31 | Voz do navegador vira apoio (status no Perfil e leitura de texto livre), sempre a melhor do aparelho, sem distorção de tom e com dicionário de pronúncia da marca | Continua útil para textos que não têm amostra gravada | — |

Licenças: Kokoro em Apache 2.0; Piper Faber e Cadu com dados de treino CC0. O modelo-base do Faber vem de outro conjunto de dados (Hi-Fi TTS); confirmar a licença dele antes de uso comercial.

## Beta6 — feedback dos testadores (28/12/2026)

| # | Decisão | Por quê |
|---|---|---|
| BETA6-1 | Voltar e avançar com o **mesmo tempo, 10 s por padrão**, escolhido em Perfil → Voz e velocidade padrão (5, 10, 15 ou 30 s); vale também para o fone, a notificação e a tela de bloqueio | Feedback: −15/+30 s perdia cenas importantes. O pulo continua levando ao começo de uma frase (decisão D1) |
| BETA6-2 | Velocidades **0,75 · 0,8 · 0,9 · 1,0 · 1,1 · 1,25 · 1,5 · 1,75 · 2,0** | Feedback: 1,0x rápido demais e 0,75x lento demais; as velocidades antigas continuam válidas, nada salvo se perde |
| BETA6-3 | O relógio da barra anda pelo **tamanho de cada trecho** (`ChapterClock`), e não mais por contagem de frases; a barra, o mini player, a notificação, o arrastar da barra e a posição salva usam a mesma régua | Bug: numa frase longa o tempo "parava" e na seguinte dava um pulo |
| BETA6-4 | Versão 1.0.0-beta6 (versionCode 19), com os avisos de software livre (LIC-1 a LIC-3) | Os testadores recebem pela Play antes de pedir a produção |

## Licenças — R1 e R2 antes da produção (15/12/2026)

| # | Decisão | Por quê |
|---|---|---|
| LIC-1 | **R1 resolvido:** o HubWise Books passa a ser software livre sob a **GPL-3.0 ou posterior**, com o repositório público (`github.com/Uchihabno/hubwise-books`) | Decisão do PO (opção A): o espeak-ng (GPL-3.0) vai dentro do app; abrir o código cumpre a licença sem atrasar o lançamento. Trocar o espeak-ng (opção B) fica como alternativa futura se o negócio exigir código fechado |
| LIC-2 | O nome HubWise, o logo e o ícone **não** entram na GPL; versões modificadas precisam de outro nome e outro ícone | A GPL cobre o código, não a marca |
| LIC-3 | O app mostra em Licenças: "software livre, GPL-3.0, sem garantia" e o endereço do código-fonte; o próprio app é o 1º item da lista | Avisos legais que a GPL exige em programas com tela |
| LIC-4 | Antes de abrir o repositório, o histórico foi auditado: nenhuma senha, chave ou arquivo `keystore.properties`/`.jks`; o único dado pessoal é o e-mail do autor nos commits | Abrir o código não pode expor nada da conta |
| LIC-5 | **R2 em avaliação:** a Faber do app foi treinada sobre a voz Lessac (licença só para pesquisa). O autor retreinou a Faber em nov/2026 sobre a base hifi_tts_92 (Hi-Fi TTS, CC BY 4.0, treinada do zero), o que resolveria a licença com crédito | A Faber nova usa "ditongos juntos" (Piper 1.5), que o sherpa-onnx 1.13.8 não faz; um pré-processamento no próprio modelo ONNX junta os pares (`android/app/scripts/faber-ditongos.py`) |
| LIC-6 | Teste automático (18 frases, transcrição pelo Whisper small): Faber atual ~24% de palavras erradas, Faber nova ~41–49%, mesmo com os ditongos e os ajustes recomendados de ruído; no Piper oficial a nova também fica pior | O PO ouviu e reprovou a Faber nova ("está pior") em 15/12/2026 |
| LIC-7 | Alternativas com licença limpa: **Cadu** (dados CC0, base rdh CC0, retreinada) teve ~26% de erros, igual à Faber atual; **Jeff** (mesmas licenças) ~90%, descartada. A Cadu precisa da mesma junção de ditongos | Amostra da Cadu enviada ao PO para escuta |
| LIC-8 | **Decisão do PO (15/12/2026):** a Faber atual (base Lessac) continua no app durante o teste fechado; Cadu também reprovada na escuta ("ainda prefiro o Faber antigo"). Antes de pedir a produção (~29/12): (1) testar a Santa (Kokoro, Apache 2.0) em velocidade e qualidade; (2) se não servir, o PO escolhe entre consultar um advogado ou lançar com a Faber assumindo o risco, registrado aqui | Melhor clareza entre as vozes testadas (~24–27% de erros na transcrição automática); app gratuito e restrito aos testadores por enquanto |

## Riscos mapeados (decidir antes da publicação comercial)

| # | Risco | Impacto | Como tratar | Quando |
|---|---|---|---|---|
| R1 | ✅ Resolvido em 15/12/2026 (LIC-1): **Licença GPL-3.0 do espeak-ng**, usado por Kokoro e Piper (e pelo sherpa-onnx) para gerar os fonemas | Distribuir o app fechado com essa peça pode obrigar a abrir o código do app | Decidir entre: app em código aberto (GPL), trocar o gerador de fonemas, ou parecer de um advogado de software | Antes de publicar na Play Store |
| R2 | Licença do modelo-base da voz **Faber**: a versão no app vem da base Lessac (só pesquisa); a retreinada vem do Hi-Fi TTS (CC BY 4.0) — ver LIC-5 a LIC-8. **Pendente:** teste da Santa antes da produção | Pode exigir atribuição ou ter outra restrição | Confirmar a licença; manter créditos na tela "Sobre" | Antes de publicar |
| R3 | **Velocidade** de geração no celular, principalmente com o Santa (Kokoro, modelo maior) | Se não acompanhar a leitura, o áudio trava | Teste técnico no 1º passo da Etapa 2; se lento, gerar trechos à frente ou converter capítulos em segundo plano | Início da Etapa 2 |
| R4 | **Tamanho do app**: ~430 MB com as 3 vozes | Download pesado, desistência na instalação | App com 1 voz embutida e as outras baixadas sob demanda; testar a versão reduzida do modelo Kokoro | Início da Etapa 2 |
| R5 | **Sem voz feminina** de qualidade entre as vozes abertas em pt-BR | Parte do público prefere voz feminina | Backlog: vozes premium na nuvem como possível plano pago | Depois do MVP |
| R6 | Pronúncia de palavras estrangeiras e nomes próprios nos livros | Leitura errada em trechos | Dicionário de pronúncia editável (já existe para a marca) | Etapa 2 |

Créditos obrigatórios a manter no app: Kokoro (Apache 2.0), Piper/vozes Faber e Cadu, sherpa-onnx (Apache 2.0) e eSpeak NG (GPL-3.0).

## Técnica — Incremento 2 (Explorar)

| # | Decisão | Motivo | Equivalente no Android |
|---|---|---|---|
| T32 | **Seletores** (`state/selectors.ts`): progresso, tempo restante, estado dos capítulos, Continue ouvindo, busca, filtro e ordenação são funções puras num só lugar | As telas não fazem contas; a regra de negócio fica testável e única | Funções do ViewModel / propriedades derivadas |
| T33 | Datas comparadas como número (`Date.parse`), não como texto | Datas com fusos diferentes ordenavam errado | `Instant` |
| T34 | Busca normaliza acentos e maiúsculas | "memorias" precisa achar "Memórias" | `Normalizer` + `lowercase()` |
| T35 | Visualização, ordenação e filtro da Biblioteca ficam nas preferências salvas; a busca não | Preferência é escolha durável; busca é momentânea | DataStore |
| T36 | Ações de livro (menu, editar, remover, ouvir) num hook compartilhado (`features/useBookActions.tsx`) | Mesmo comportamento na Biblioteca e nos Detalhes, escrito uma vez | ViewModel compartilhado + ModalBottomSheet |
| T37 | `player/load` só aceita livro com narração pronta; livro concluído recomeça; capítulo escolhido começa do início | Evita tocar livro sem voz e define o "Ouvir de novo" | Regras no ViewModel do player |
| T38 | `pop()` na navegação: sai da tela sem passar pelos overlays | Depois de remover o livro aberto, o diálogo ainda está fechando e o "voltar" comum fecharia só ele | `popBackStack()` |
| T39 | Descubra com 3 obras em domínio público (Quincas Borba, Senhora, O Ateneu), sinopses escritas para o projeto; entram como "Aguardando narração" | Exemplo honesto de catálogo sem direitos autorais | Catálogo local / remoto |

### Correções da revisão independente do Incremento 2 (23/11/2026)

| # | Decisão | Motivo |
|---|---|---|
| T40 | Tocar no capítulo atual retoma de onde parou; tocar em outro capítulo de um livro já começado pede confirmação | Um toque apagava o progresso sem aviso, ao contrário do "Recomeçar" |
| T41 | Filtro salvo sem chip correspondente vale como "Todos" | Ao esvaziar uma categoria, a biblioteca parecia vazia sem nenhum filtro visível |
| T42 | Tema claro: `--warning` #8F5C0F e `--error` #C23A3A | "Aguardando narração" e "Remover" estavam abaixo do AA |
| T43 | Overlays mantêm o conteúdo durante a animação de saída; menu abre o próximo passo sem intervalo; foco volta ao título quando a origem some | Sheet piscava vazio, Esc no intervalo fechava a tela e o foco se perdia |
| T44 | Edição dentro de `<form>` (Enter salva); tempo restante considera a velocidade do livro; contagem oculta quando não há resultado; "Progresso" ordena em andamento → não iniciados → concluídos; aviso sobe quando há mini-player | Ajustes de uso e leitura apontados na revisão |

## Técnica — Incremento 3 (Criar)

| # | Decisão | Motivo | Equivalente no Android |
|---|---|---|---|
| T45 | Seletor de demonstração com 7 arquivos fixos (`data/importCatalog.ts`): 3 livros em domínio público e 4 casos de erro | O navegador do protótipo não lê arquivos do celular; os erros que o app real terá ficam demonstráveis | Seletor do sistema (`ACTION_OPEN_DOCUMENT`) |
| T46 | Cada erro aparece na etapa em que seria descoberto (formato na seleção; corrompido ao ler; vazio e escaneado ao extrair) | O usuário entende o que deu errado e o app real seguirá a mesma ordem | Exceções tipadas no leitor de arquivos |
| T47 | Importação → Processamento → Narração usam `replace` na pilha | "Voltar" leva para onde o usuário começou, e não para uma etapa já concluída | `popUpTo` no Navigation Compose |
| T48 | O livro entra na biblioteca ao fim do processamento, antes da narração | Se o usuário sair, não perde o trabalho; o livro fica "Aguardando narração" | Gravação no Room ao fim do Worker |
| T49 | Enquanto processa ou gera, o "voltar" é interceptado (`registerOverlay`): no processamento pede confirmação; na geração, cancela e fica na tela | Evita perder trabalho por um toque acidental | `BackHandler(enabled = emAndamento)` |
| T50 | Livro de duplicata detectado pelo id da obra; o app oferece abrir o existente | Evita duas cópias com progresso separado | Chave única no Room |
| T51 | Duração estimada: ~66 s de narração por página em 1x, distribuída entre os capítulos | Ordem de grandeza realista para o resumo e a narração | Duração real vem do áudio gerado |
| T52 | `book/setNarration` grava voz e velocidade e marca o livro como pronto; "Usar nos próximos livros" atualiza o padrão nas preferências | Separa a configuração do livro da preferência geral | ViewModel da Narração + DataStore |
| T53 | Etapas simuladas encurtam com "reduzir movimento" | Respeita a preferência de acessibilidade do sistema | `Settings.Global.ANIMATOR_DURATION_SCALE` |
| T54 | Cancelar a **geração** não pede confirmação (só o processamento pede) — aprovado pelo Bruno em 23/11/2026 | Na geração nada é perdido: o livro continua na biblioteca e recomeçar é um toque. No processamento, cancelar descarta o arquivo | — |

### Correções da revisão independente do Incremento 3 (23/11/2026)

| # | Decisão | Motivo |
|---|---|---|
| T55 | Durante a geração, voz, velocidade e "Usar nos próximos livros" ficam travados, e a escolha é congelada no toque em "Gerar audiobook" | Trocar a voz no meio gravava a voz errada e reiniciava a geração |
| T56 | O foco acompanha o conteúdo: aviso de erro, título do resumo, bloco de progresso e, ao cancelar, o botão "Gerar audiobook" | Botões que somem deixavam o foco perdido no teclado e no leitor de tela |
| T57 | "Gerar audiobook" fica fixo no rodapé da Narração | No celular o botão ficava abaixo da dobra |
| T58 | "Importados recentemente" mostra só livros vindos do importador; título do resumo é "Livro importado" | Rótulos precisam dizer a verdade: livros de demonstração não foram importados, e o livro ainda não tem narração |
| T59 | Capas dentro de botões que já dizem o título são decorativas para leitores de tela (`decorative`) | Evita o título lido duas vezes |
| T60 | Trocar a velocidade para a prévia em andamento | A prévia seguia na velocidade antiga |

Pendência registrada para a Etapa 2: a lógica de processamento e geração vive nas telas (timers). No Android ela vai para um ViewModel + Worker; no protótipo fica assim por ser simulação.

## Técnica — Incremento 4 (Ouvir e ajustar)

| # | Decisão | Motivo | Equivalente no Android |
|---|---|---|---|
| T61 | Relógio global (`usePlaybackClock`) no app, não na tela do Player | O tempo anda em qualquer aba, como num app de áudio | MediaSessionService |
| T62 | `player/tick` usa o tempo real decorrido (limitado a 5 s) × velocidade do livro | Timers do navegador atrasam em segundo plano; a posição continua correta | Posição vinda do ExoPlayer |
| T63 | Gravação da posição: pausa, seek, capítulo, velocidade, a cada 15 s e em pausas automáticas (timer, fim de capítulo, fim do livro); o tick não grava | Não perde posição e não grava a cada segundo (T4) | Room a cada poucos segundos e ao pausar |
| T64 | Regras de fim: ao fim do capítulo segue para o próximo, ou pausa se "Pausar entre capítulos"; ao fim do livro marca concluído e pausa; play em livro concluído recomeça | Comportamento previsível de audiobook | Mesmas regras no ViewModel |
| T65 | Timer de desligamento conta em tempo de relógio; "fim do capítulo" pausa na virada | O usuário pensa em minutos reais, não em minutos de áudio acelerado | Timer no serviço de mídia |
| T66 | Texto sincronizado de demonstração = resumos escritos para o protótipo, identificados na tela; tempo de cada frase proporcional ao tamanho | Não reproduzir de memória textos que poderiam sair imprecisos; no app o texto vem do arquivo | Texto do arquivo + marcas de tempo do motor de voz |
| T67 | Alternância Capa ⇄ Texto no topo (ícone) em vez de seletor | Cabe a capa e os controles na tela do celular sem rolar | Ícone na TopAppBar |
| T68 | Estatística "tempo ouvido" soma tempo de relógio; a demo começa com 4 h 12 min, coerentes com o progresso dos livros de exemplo | Mostrar um Perfil realista desde o primeiro uso | Soma real no Room |
| T69 | Perfil real substitui o provisório; idioma do app fica fora (só pt-BR por enquanto) | Opções que não funcionam não aparecem | — |

### Correções da revisão independente do Incremento 4 (23/11/2026)

| # | Decisão | Por quê | Na Etapa 2 (Android) |
|---|---|---|---|
| T70 | Moldura do celular: `.device.device--none` (antes a regra perdia por especificidade) | No celular sobravam 20px de rolagem lateral e a barra inferior ficava cortada | — |
| T71 | Abrir outro livro no player pausa e desliga o timer do livro anterior | O timer foi escolhido para aquele livro; tocar sozinho o novo livro surpreende | Mesma regra no ViewModel do player |
| T72 | Na virada de capítulo, o tempo que sobrou da batida continua no capítulo seguinte | Em velocidade alta a posição "perdia" segundos a cada virada | O motor de mídia já faz isso |
| T73 | Com a aba em segundo plano o relógio aceita saltos de até 120 s (antes 5 s) | O navegador atrasa timers em segundo plano e o progresso ficava para trás | Reprodução em segundo plano real (Media3) |
| T74 | Ao abrir o app, o player só mantém livro com narração pronta | Dado salvo inconsistente não pode abrir um player vazio | Validação ao carregar do Room |
| T75 | "menos de 1 min" quando falta menos de um minuto | "0 min" parecia erro | Mesmo texto |
| T76 | Ouvir a prévia de uma voz pausa o livro | Duas vozes ao mesmo tempo | Foco de áudio (AudioFocus) |
| T77 | Botão tocar sem `aria-pressed`; texto sincronizado com `role="region"` | Leitor de tela anunciava "alternar" em vez de "Tocar/Pausar" e não achava a região | TalkBack: contentDescription |

## Etapa 2 — decisões aprovadas pelo PO (23/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| E1 | Um módulo Gradle só, organizado em pastas por camada (`domain`, `data`, `di`, `ui`) | Mais fácil de aprender e navegar; dividir em módulos quando o app crescer |
| E2 | Injeção de dependências manual (`AppContainer`), sem Hilt | Menos "mágica"; o Hilt pode entrar depois sem reescrever telas |
| E3 | Código Android em `android/app/`, no mesmo repositório | Produto inteiro num lugar só |
| E4 | Claude escreve e revisa; o Kiro pode assumir incrementos em branch própria; o PO valida no celular | Mesmo processo da Etapa 1 |
| E5 | A1 começa em paralelo ao A0; só o A4 depende do teste das vozes | A fundação não depende do motor de voz |

## Técnica — A1 · Fundação Android (24/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A1-1 | Versões fixadas: AGP 8.7.3, Gradle 8.11.1, Kotlin 2.0.21, Compose BOM 2024.12.01, minSdk 26, compile/targetSdk 35 | Iguais ao teste das vozes (A0); nada de versão "mais recente" automática |
| A1-2 | `android/app` é ao mesmo tempo o projeto e o módulo (plugin aplicado na raiz) | Evita a pasta `android/app/app` e é coerente com E1 |
| A1-3 | Tema Compose criado a partir dos tokens do protótipo (`HubWiseColors`), com o `MaterialTheme` alimentado por eles | Mantém o contraste AA já validado; componentes prontos do Material herdam as cores |
| A1-4 | Montserrat embutida (400/500/600/700, subconjunto latino com acentos), sem fontes baixáveis | Funciona sem internet e sem Google Play Services |
| A1-5 | Ícones do Lucide redesenhados como `ImageVector`, sem a biblioteca de ícones do Material | Mesmo traço do protótipo e APK menor |
| A1-6 | Abertura em duas fases: a do sistema (Android 12+) só enquanto as preferências carregam; depois a animada do protótipo (2,4 s, toque pula) | O Android 12+ sempre mostra a abertura do sistema; assim a transição fica contínua |
| A1-7 | Livros de exemplo criados uma vez, com marca no DataStore (`demo_seeded`) | Se o usuário apagar tudo no A2, os exemplos não voltam |
| A1-8 | Banco com chave estrangeira em cascata (apagar livro apaga capítulos) e esquema exportado em `schemas/` | Base para migrações sem perder a biblioteca |
| A1-9 | Valores desconhecidos no banco viram padrão seguro (mapper), como o `validate.ts` | Dado estranho não derruba o app |
| A1-10 | Abas pela Navigation Compose: voltar de qualquer aba leva ao Início; no Início fecha o app | Comportamento padrão do Android que o usuário espera |
| A1-11 | Testes no computador com Robolectric (banco, preferências, telas e capturas) | Valida sem celular nem emulador; capturas servem de revisão visual |
| A1-12 | Saudação "Olá, Bruno!" fixa, como no protótipo | Nome do usuário entra quando houver perfil (A7) |

### Correções da revisão independente do A1 (24/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A1-13 | Barra de status descontada só uma vez (pelo `Scaffold`) | Títulos das abas ficariam ~24 dp mais baixos no celular |
| A1-14 | Inserção com `ABORT`, nunca `REPLACE`; atualizar livro será com `@Update`/`@Upsert` (A2/A5) | No SQLite "substituir" apaga a linha e o CASCADE apagaria os capítulos |
| A1-15 | Porcentagem calculada em `Double`, como o protótipo | 26,5% virava 26% em vez de 27% |
| A1-16 | "Continue ouvindo" derivado da mesma lista e com estado "carregando" | Evita piscar "Nenhum livro em andamento" ao abrir |
| A1-17 | Pontos do onboarding com 48 dp de toque; foco vai para "Começar agora" no último slide | Acessibilidade (igual à correção 1.1 do protótipo) |
| A1-18 | Preferências corrompidas voltam ao padrão em vez de fechar o app | Mesma ideia da T15 do protótipo |
| A1-19 | Todos os estilos de texto do Material em Montserrat; ícone da aba ativa em `accent`; barra de progresso contínua; brilho da abertura centrado a 42% | Fidelidade ao protótipo |
| A1-20 | Ícone adaptativo em escala 1,15 | Mantém o desenho dentro da área segura de qualquer formato de ícone |
| A1-21 | Abertura recomeça se a tela girar durante os 2,4 s (aceito) | Caso raro e inofensivo; não vale a complexidade |
| A1-22 | `allowBackup` ligado sem regras por enquanto; regras de backup entram no A3, junto com os arquivos importados (limite de 25 MB) | Hoje banco e preferências voltam juntos sem risco |
| A1-23 | Testes reforçados: toque que pula a abertura, girar a tela mantém a aba, "Pular" grava a apresentação vista, CASCADE sem ajuda manual | Pontos da revisão que passavam sem provar o critério |

## Técnica — A2 · Biblioteca e Detalhes (24/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A2-1 | Regras de busca, filtro, ordenação, estado dos capítulos e "ouvir" em `domain/Library.kt` (Kotlin puro, testadas) | Mesma separação do protótipo (T32): telas não fazem contas |
| A2-2 | Busca sem acento com `Normalizer` (NFD) e ordem alfabética com `Collator` pt-BR | "memorias" acha "Memórias"; "Á" ordena junto com "A" |
| A2-3 | Atualizar livro com `@Update` (só a linha do livro); adicionar com `@Insert(ABORT)`; remover por id | Nunca apaga capítulos (A1-14) |
| A2-4 | Livro carregado no player guardado no DataStore (`player_book_id`); remover esse livro esvazia o player; o player só mostra livro com narração pronta | Mesma regra do protótipo (T37, T74) |
| A2-5 | Cada aba tem a própria pilha (Início → Detalhes, Biblioteca → Detalhes); tocar na aba em que você já está volta ao começo dela | Detalhes "por cima" da aba de origem, com a barra inferior marcando a aba certa |
| A2-6 | Ações de livro num lugar só (`BookActionsHost` + `BookActionsState` com `Saver`) usado pela Biblioteca e pelos Detalhes | Mesmo comportamento nas duas telas (T36); girar a tela não fecha o menu |
| A2-7 | Avisos curtos do ViewModel por um canal (`Channel`) mostrados em snackbar, um de cada vez | Cada aviso aparece uma vez, mesmo se a tela girar |
| A2-8 | Botões de funções futuras (Importar, Configurar narração) avisam em qual incremento chegam | Sem botão sem ação (T14) |
| A2-9 | Player provisório: mostra o livro carregado, capítulo e progresso, e avisa que o áudio chega no A5 | O fluxo "Ouvir → Player" já fica ligado de ponta a ponta |
| A2-10 | Testes de tela acionam botões pela ação de acessibilidade (`OnClick`) | No Robolectric, toques simulados não chegam às janelas de folhas e diálogos; a ação é a mesma que o TalkBack usa |

### Correções da revisão independente do A2 (24/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A2-11 | Toda mudança em livro lê o registro atual do banco e grava numa transação (`BookDao.updateWith`) | Favoritar e editar seguidos (e, no A5, o player salvando a posição) não apagam mais um ao outro |
| A2-12 | Adicionar livro já existente é ignorado sem erro, e o aviso só aparece se o livro entrou | Dois toques em "Adicionar" fechavam o app; o mesmo caminho servirá à importação (A3) |
| A2-13 | A busca da Biblioteca some ao trocar de aba ou girar a tela | Igual ao protótipo: a busca é momentânea (T35) |
| A2-14 | Na grade, capa, progresso, título e situação formam um botão só, lido inteiro pelo TalkBack | Tocar no título também abre; sem leitura duplicada |
| A2-15 | Velocidade como no protótipo ("1.0x", "1.25x"); tempo restante arredonda para cima ("menos de 1 min", nunca "0min") | Fidelidade (formatSpeed e T75) |
| A2-16 | Favorito nos Detalhes é uma chave liga/desliga ("Favorito, ligado"); ordenação é um grupo de opções únicas | Acessibilidade (igual ao `aria-pressed` e radiogroup do protótipo) |
| A2-17 | Ids de livro codificados nas rotas de navegação | Arquivos importados no A3 podem ter "/" ou "?" no nome |
| A2-18 | Estante da Início e "Mais recentes" mostram os livros importados mais recentemente primeiro (aceito) | Diferença pequena da ordem do protótipo; mais útil quando a biblioteca crescer |
| A2-19 | Testes novos: corridas e duplicidade no ViewModel, recomeçar, livro não encontrado, Detalhes pela Início, player esvaziado, estados vazios, busca ao trocar de aba; toques reais fora de folhas | Pontos que a revisão apontou sem cobertura |

## Técnica — A3 · Importação real (24/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A3-1 | Seletor de arquivos do sistema (`OpenDocument`) com PDF, EPUB, TXT e "octet-stream"; o formato é conferido depois pela extensão e pelos primeiros bytes | Sem permissão de armazenamento; alguns gerenciadores não reconhecem .epub |
| A3-2 | O arquivo escolhido é copiado para a pasta temporária do app antes de processar | O acesso ao original pode expirar enquanto o processamento roda |
| A3-3 | Processamento no WorkManager (`ImportWorker`), com a etapa atual publicada como progresso; a lógica fica no `ImportProcessor`, testável sem WorkManager | Continua com o app minimizado (H2.2); etapas iguais ao protótipo |
| A3-4 | EPUB lido como ZIP em memória (sem gravar arquivos internos no disco) + jsoup; capítulos pela ordem de leitura e nomes do sumário (nav ou NCX) | Evita "ZIP slip"; jsoup é MIT e tolera HTML imperfeito |
| A3-5 | PDF com PdfBox-Android (Apache 2.0); capítulos por marcadores → títulos no texto → blocos de 10 páginas; menos de 20 caracteres por página = "PDF sem texto selecionável" | Mesmos erros do protótipo, sem OCR no MVP |
| A3-6 | TXT em UTF-8 e, se inválido, Windows-1252; capítulos por "Capítulo/Parte/Livro + número", depois números romanos isolados, depois partes de ~3.000 palavras | Acentos corretos em arquivos antigos; livros brasileiros de domínio público usam esses padrões |
| A3-7 | Duração estimada por palavras (150 por minuto em 1x); páginas estimadas por 250 palavras quando o formato não tem páginas | Base honesta até o A4 medir o áudio real |
| A3-8 | Banco versão 2: coluna `sourceHash` (SHA-256 do arquivo) com migração 1→2 testada | Reconhecer o mesmo arquivo importado de novo sem apagar a biblioteca de quem já instalou |
| A3-9 | Texto de cada capítulo guardado em `files/books/<id>/<n>.txt` (pasta privada); remover o livro apaga a pasta; cancelamento apaga o texto já gravado | O motor de voz (A4) lê daqui; nada fica órfão |
| A3-10 | Processando substitui Importar na pilha; o voltar durante o processamento pede confirmação; o resultado traz nome do arquivo e etapa | Igual ao protótipo (T47, T49); o WorkManager descarta o progresso ao terminar |
| A3-11 | Livro importado entra como "Aguardando narração", categoria Literatura e autor "Autor desconhecido" quando o arquivo não informa (editável) | O usuário corrige pelo menu Editar |
| A3-12 | Capa extraída do EPUB/PDF fica para depois; por enquanto a capa é gerada a partir da impressão digital do arquivo | Escopo do A3; o mesmo arquivo sempre gera a mesma capa |

### Correções da revisão independente do A3 (24/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A3-13 | EPUB: o texto é extraído percorrendo todos os nós, com parágrafo novo a cada bloco (div, section, p, li…) | Conversores que usam `<div>` perdiam o texto inteiro |
| A3-14 | EPUB: só os arquivos de texto são lidos do ZIP, cada um com até 20 MB e no máximo 100 MB somados | "Zip bomb" de 400 KB estourava a memória |
| A3-15 | Uma importação por vez (`Mutex`); guardar o texto e adicionar o livro acontecem juntos e sem interrupção; a pausa visual vem antes | Duas importações do mesmo arquivo apagavam o texto; cancelar no fim deixava o livro |
| A3-16 | Cancelar espera o resultado real: se já tinha terminado, mostra o livro importado em vez de fechar | O diálogo prometia algo que podia não acontecer |
| A3-17 | PDF aberto direto do arquivo com dados temporários em disco; impressão digital calculada em partes; limite de 100 MB (TXT: 30 MB) com o erro "Arquivo grande demais" | Livros grandes não estouram a memória; o erro antigo dizia "corrompido" |
| A3-18 | Formato e tamanho conferidos ANTES de copiar; cópia com teto; cópia pela metade apagada; sobras antigas limpas ao abrir o app | Um vídeo de 4 GB escolhido por engano era copiado inteiro |
| A3-19 | A importação começa pelo ViewModel (estado "abrindo" e id da tarefa), não por callback da tela; falha mostra "Não foi possível abrir o arquivo" | Girar a tela ou arquivo só na nuvem deixavam a tela girando para sempre |
| A3-20 | EPUB: vários capítulos no mesmo arquivo são separados pelas âncoras do sumário; itens que não são HTML ficam de fora; nomes com "+" e "%" funcionam; numeração depois de filtrar | Casos comuns em EPUBs do Projeto Gutenberg e de conversores |
| A3-21 | PDF: cabeçalho/rodapé repetido e número de página saem do texto (título de capítulo repetido fica e é juntado); marcadores aninhados; palavra cortada na virada de página é juntada | Cada página virava um capítulo e números entravam na narração |
| A3-22 | TXT: UTF-16 (com ou sem marca) reconhecido; arquivo de uma linha por parágrafo dividido em partes de até 3.000 palavras | O "Unicode" do Bloco de Notas virava lixo; TXT comum virava um capítulo de dezenas de horas |
| A3-23 | Títulos de capítulo exigem número em algarismo, romano maiúsculo ou ordinal; acento maiúsculo reconhecido ("CAPÍTULO") | "Livro vi o que…" e "parte civil" viravam capítulos |
| A3-24 | Ao terminar, o título do livro importado recebe o foco; duplicata diz qual livro; tarefa já apagada mostra "Importação não encontrada" | Acessibilidade e casos de borda |
| A3-25 | Aceitos e documentados: palavras compostas cortadas no fim da linha do PDF perdem o hífen ("bemestar"); tocar na aba atual sai de Processando sem cancelar (a importação continua e o livro aparece na biblioteca); se o processo morrer logo após adicionar, a nova tentativa mostra "já está na biblioteca" | Raros e sem perda de dados |

## Técnica — A4a · Escolha da narração (24/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A4a-1 | O A4 foi dividido: A4a (tela Narração, prévias, padrões) agora; A4b (motor de voz gerando o livro) depois das medições do teste das vozes (A0) | Não parar o desenvolvimento esperando o teste |
| A4a-2 | "Salvar escolha" grava voz e velocidade no livro, que continua "Aguardando narração" até o A4b | Honesto: ainda não há áudio para tocar |
| A4a-3 | Livros novos (importados e do Descubra) já nascem com a voz e a velocidade padrão; a Narração sempre abre com a escolha guardada no livro; os Detalhes mostram "Voz escolhida… (aguardando geração)" | A escolha salva aparece ao reabrir (revisão B1) |
| A4a-4 | Prévia = amostra MP3 gravada com o motor da voz (as mesmas do protótipo), tocada pelo MediaPlayer com velocidade sem mudar o tom; foco de áudio "curto" (outro app abaixa o volume); para ao sair da tela, ao minimizar o app e ao trocar a velocidade | Mesmo som do protótipo e do motor real; comportamento de app de áudio |
| A4a-5 | "Ouvir" ou capítulo de livro sem narração abre a tela Narração (antes avisava o A4) | Substitui A2-8 para esse botão |
| A4a-6 | Perfil: voz e velocidade padrão na própria página (não em folha); cada toque grava só o que mudou, e o passo da velocidade é calculado dentro da gravação | Toques rápidos não se desfazem (revisão I2); menos toques que o protótipo |
| A4a-7 | "Salvar escolha" com trava contra toque duplo; botões − e + desativados nos limites; um anúncio do TalkBack por toque (a duração estimada) | Revisão I1, M3, M4 |
| A4a-8 | Ícone próprio por voz (livro, ondas, microfone) e ■ para parar a prévia | Fidelidade ao VoiceCard do protótipo |

## A0 · Teste das vozes no celular — decisão do PO (24/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A0-1 | **Piper faber com 2 threads** é a voz do app (opção A): gera e toca na hora | RTF médio 0,21 (pior caso 0,33), primeiro áudio em ~1,1 s e pico de 433 MB no POCO X6 Pro (`android/spike-tts/RESULTADOS.md`) |
| A0-2 | **Kokoro pm_santa (int8)** vira a futura "voz premium" (opção B), que prepara o capítulo antes de tocar; incremento depois do A8 | Voz mais natural, mas RTF 1,57: mais lenta que a fala |
| A0-3 | Descartados: Piper cadu (reprovada na escuta pelo PO) e Kokoro normal (RTF ~4 e pico de 742 MB) | Qualidade e desempenho |
| A0-4 | 2 threads em todas as vozes | 4 threads não ajudaram, e no Kokoro int8 pioraram (núcleos econômicos e aquecimento) |
| A0-5 | O PO quer vozes melhores no futuro: o app ganha um catálogo de vozes preparado para receber novas vozes | Pedido do PO em 25/11/2026 |

## Técnica — A4b · Voz gerada no celular (25/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A4b-1 | A voz Piper faber vai **dentro do APK** (assets), fora do Git: `android/app/scripts/preparar-voz.ps1` baixa e confere o SHA-256; o build falha com instrução se a voz ou o AAR faltarem | Decisão do PO: funciona offline desde a 1ª abertura. O APK fica com ~121 MB |
| A4b-2 | Na 1ª leitura, a voz é copiada do APK para o armazenamento interno (pasta temporária e troca no fim; marca de versão; checagem de espaço com 20% de folga) | O motor precisa de arquivos de verdade. Uma cópia pela metade nunca é usada, e uma voz nova numa atualização é copiada de novo |
| A4b-3 | Catálogo de vozes: Faber (instalada) e Santa (premium · em breve, com amostra, mas não pode ser escolhida); Cadu removida. Voz não instalada em livro ou padrão vira Faber | D2 aprovada pelo PO; catálogo preparado para vozes novas |
| A4b-4 | Banco v3: coluna `positionSentence`; vozes diferentes de Faber viram Faber; livros importados (com `sourceHash`) aguardando narração ficam prontos | Ninguém perde a biblioteca na atualização |
| A4b-5 | Livro importado nasce pronto para ouvir (`READY`), com a voz e a velocidade padrão | D1 aprovada pelo PO. A voz gera na hora |
| A4b-6 | A posição é salva a cada trecho, **antes** de tocá-lo (capítulo, trecho e segundos estimados, proporcionais ao trecho no capítulo); "Ouvir" retoma no trecho salvo, e ◀ ▶ começam o capítulo do início | D3 aprovada pelo PO. Ao voltar, o trecho interrompido é repetido do começo |
| A4b-7 | Texto dividido em trechos de 40 a 280 caracteres pela pontuação; linhas sem letras ("* * *") ignoradas | A voz começa logo e não lê separadores |
| A4b-8 | Duas esteiras: geração (uma thread, que o motor exige) e reprodução (AudioTrack em fluxo), com fila de 3 trechos; pausa pelo próprio AudioTrack | O Piper gera ~5x mais rápido que a fala: a fila nunca esvazia |
| A4b-9 | Toda falha vira mensagem na tela (falta de espaço, áudio ocupado, erro do motor); o app nunca fecha por causa da voz; livro removido durante a leitura para sem erro | H6 |
| A4b-10 | Mudar a velocidade com o livro tocando recomeça do mesmo trecho na velocidade nova; "Ouvir de novo" zera o progresso e lê desde o início | Comportamento esperado de um player |
| A4b-11 | Só arm64-v8a no APK | O sherpa-onnx só tem bibliotecas úteis para celulares de 64 bits, e assim o APK fica menor |
| A4b-12 | Fora do A4b: tocar com a tela apagada ou em segundo plano, notificação, fone e barra de avanço (A5); destaque do texto (A6); voz premium (depois do A8); dicionário de pronúncia (A6/A7) | Escopo combinado |
| A4b-13 | Riscos registrados para o A8: espeak-ng com licença GPL-3.0 dentro do APK; base de treino da voz Faber (lessac) sob licença de pesquisa; licença do onnxruntime a confirmar | `android/spike-tts/LICENCAS.md`. Não há impedimento para uso pessoal |

### Correções da revisão independente do A4b (25/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A4b-14 | O resultado da importação tem "Ouvir" como ação principal ("Pronto para ouvir com a voz Faber…"); a Narração e os Detalhes não falam mais em "aguardando o A4b" | H5.1 e H5.2 não estavam atendidos |
| A4b-15 | Ouvir outro livro, escolher um capítulo nos Detalhes ou "Recomeçar" param a leitura em andamento antes de gravar | A voz continuava falando escondida, ou gravava a posição antiga por cima da escolhida |
| A4b-16 | Parar, ◀ ▶ e trocar de livro cancelam a leitura antiga **antes** de destravar o alto-falante, e a leitura confere se foi cancelada depois de cada trecho | Corrida que salvava um trecho que ninguém ouviu |
| A4b-17 | Livro ouvido antes do A4b (posição só em segundos) retoma no trecho estimado pelos segundos | O Mistborn da prévia voltaria ao começo do capítulo |
| A4b-18 | Sem texto em nenhum capítulo a partir do atual: mensagem, sem marcar como concluído; fim do livro espera o alto-falante tocar o que resta (até 3 s) | O livro era marcado como concluído por engano, e a última palavra podia ser cortada |
| A4b-19 | Foco de áudio negado mostra "Outro app está usando o áudio"; perda de foco "abaixável" também pausa | Voz falada não fica boa por baixo de outro som |
| A4b-20 | Salvar a Narração com o livro pausado não volta a tocar sozinho (a velocidade nova vale no próximo "Ouvir"); tocando, continua do mesmo trecho já na velocidade nova | Respeitar a pausa do usuário |
| A4b-21 | O TalkBack anuncia preparo, erro e fim do livro (não cada trecho); a checagem de texto do livro é feita uma vez por livro, e não a cada redesenho | Acessibilidade (H6.1) e desempenho |

## Técnica — A5 · Player real (25/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A5-1 | Media3 1.6.1: o app expõe um `Player` próprio (`NarratorPlayer`, SimpleBasePlayer) que comanda o Narrator; `PlaybackService` (MediaSessionService) publica a sessão | O Android dá notificação, tela de bloqueio, fone, Bluetooth, Android Auto e relógio a qualquer Player; a voz gerada na hora não é um arquivo de áudio comum |
| A5-2 | Permissões novas: `FOREGROUND_SERVICE` e `FOREGROUND_SERVICE_MEDIA_PLAYBACK`; serviço `mediaPlayback` exportado (exigência da sessão de mídia para fone, Auto e relógio) | Ouvir com a tela apagada (H1). A notificação de mídia dispensa a permissão de notificações |
| A5-3 | Cada capítulo é um item da lista do Player; ⏮ ⏭ (fone, notificação) sempre trocam de capítulo, igual aos ◀ ▶ do app | H2.1 e consistência entre os controles |
| A5-4 | −15 s / +30 s e a barra pulam trechos inteiros, pelo tempo real dos trechos já gerados ou estimado pelos caracteres (`SeekPlan`); parado, só mudam a posição salva | Decisões D1 e D2 do PO |
| A5-5 | Tirar o fone ou desconectar o Bluetooth pausa (também durante o preparo da voz) | Decisão D3 do PO |
| A5-6 | Sem leitura em andamento, o Player fica "parado" (sem notificação); pausado, a notificação continua; o Media3 1.6 mantém o primeiro plano por 10 min após a pausa | Não mostrar notificação de algo que não tocou; H1.4 |
| A5-7 | Fechar o app pelos recentes: tocando, continua; pausado, encerra | H1.5 |
| A5-8 | Capa da notificação desenhada a partir da cor do livro (PNG, guardado por livro) | H1.2 |
| A5-9 | Timer: 15/30/45/60 min ou fim do capítulo; vive no app (funciona com a tela apagada); o Player mostra o tempo restante ("29:41") | H5 (protótipo) |
| A5-10 | Mini player acima do menu em todas as abas, menos no Player | H4 (protótipo) |
| A5-11 | Velocidade pela folha do Player vale na hora, do mesmo trecho | Protótipo: "Vale para este livro" |

### Correções da revisão independente do A5 (25/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A5-12 | Pausar durante o preparo da voz é guardado: o áudio já nasce pausado | Fone tirado, timer, ligação ou pausa da notificação nesse intervalo eram ignorados |
| A5-13 | −15/+30 usam sempre o capítulo atual (lido ou salvo), nunca um capítulo antigo da memória | Depois do timer "fim do capítulo" ou de ⏭ parado, o pulo voltava ao capítulo anterior |
| A5-14 | Tocar pela notificação com o app fechado espera o livro carregar; se não virar leitura, o serviço cumpre a regra de primeiro plano e sai dela | Evita o Android fechar o app ("serviço não entrou em primeiro plano a tempo") |
| A5-15 | Media3 atualizado de 1.5.1 para 1.6.1 | A 1.6 mantém o primeiro plano 10 min após pausar (H1.4); na 1.5.1 o HyperOS podia matar o app logo após a pausa |
| A5-16 | "Tocar" repetido durante o preparo (duplo toque, fone) não recomeça; "fim do capítulo" no último capítulo se desliga com o fim do livro | Revisão |

### Correção após a validação do A5 no celular (25/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A5-17 | Pausado, a esteira de reprodução espera: não empurra trechos para o buffer, não avança a barra e não salva posição | O PO viu a barra correr com o livro pausado; a posição ficava salva à frente do que foi ouvido |
| A5-18 | A barra e o relógio andam suave dentro do trecho, pelo tempo real do áudio (e congelam na pausa); no fim do trecho chegam exatamente à fatia dele | O PO viu o relógio pulando de trecho em trecho |
| A5-19 | A barra e o relógio leem a posição real do alto-falante (amostras já tocadas, `playbackHeadPosition`) e sabem onde cada trecho começa; a estimativa por tempo fica só como reserva | O PO viu o relógio pular ~6 s ao tirar da pausa: o trecho "atual" da leitura fica à frente do som (o buffer do alto-falante guarda o fim do trecho anterior) |

## Técnica — A6 · Texto sincronizado (25/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A6-1 | O texto mostrado é a lista de trechos que a voz lê (mesmo `Sentences.split`), sem a formatação original | Decisões D1 e D2 do PO |
| A6-2 | Trecho atual = o que o alto-falante está tocando (`heard()`); parado, o trecho salvo; livro só com segundos (antigo), estimado pela barra | Destaque certo inclusive depois de a tela ficar apagada (H2.2) |
| A6-3 | Capa ⇄ Texto e o tamanho da letra (A−/A/A+ = 15/17/20 sp) ficam nas preferências | H1.3 e H5 (D3) |
| A6-4 | Rolagem automática deixa o trecho atual com contexto acima; para quando o dedo de fato rola o texto; "Voltar ao trecho atual" reativa; "remover animações" respeitado | H3 |
| A6-5 | Tocar num trecho: tocando, continua dali; parado ou pausado, só muda a posição | H4.1 (mesma regra do −15/+30 do A5) |

### Correções da revisão independente do A6 (25/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A6-6 | O trecho de destino vai no estado desde o "Ouvir" (o destaque não salta para o começo durante o preparo); a leitura antiga é esquecida ao recomeçar ou parar | O destaque ia ao trecho 0 e depois a um trecho antes do certo |
| A6-7 | Uma só animação por trecho; ao abrir um capítulo, vai direto ao trecho atual | O texto subia e descia a cada trecho |
| A6-8 | Caixa do texto com ~42% da altura da tela; a rolagem automática só desliga se a lista de fato andou | Em celular pequeno, rolar a página desligava a rolagem automática |
| A6-9 | Trechos são "toque para ouvir a partir daqui" (sem "botão, selecionado" em cada parágrafo para o TalkBack); tocar durante o preparo não recomeça; botões A−/A/A+ com 48 dp | Acessibilidade e revisão |

## Técnica — A7 · Pronúncia e Perfil (26/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A7-1 | Dicionário de pronúncia: a palavra é trocada por "como deve soar" antes de cada trecho virar voz; palavra inteira (letras e números acentuados contam como parte da palavra), sem diferenciar maiúsculas, as mais longas primeiro; o texto mostrado não muda | Decisões D1 (escrever como se fala) e D2 (um dicionário para todos os livros) |
| A7-2 | O dicionário vale na hora, inclusive com o livro tocando (a partir do próximo trecho gerado) | H1.3 |
| A7-3 | "▶ Ouvir" fala o texto com a voz do app numa faixa curta à parte; se o livro estiver tocando, pausa antes | H1.2 |
| A7-4 | Banco v4: tabelas `pronunciations` (palavra única, sem diferenciar maiúsculas) e `listening_days` (dia → segundos); migração só cria tabelas | Nada da biblioteca muda |
| A7-5 | Tempo ouvido = áudio entregue ao alto-falante (sem o preparo), somado em memória e gravado a cada 30 s e ao pausar, parar ou terminar | Decisão D3; não escrever no banco a cada trecho |
| A7-6 | Sequência = dias seguidos com pelo menos 1 minuto; hoje ainda sem ouvir não quebra a sequência | H2.3 |
| A7-7 | ~1 s de silêncio entre capítulos (respeita a pausa) | Decisão D4 |
| A7-8 | Mini player ganha a barrinha de progresso do capítulo | H3 (protótipo) |

### Correções da revisão independente do A7 (26/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A7-9 | Salvar ou apagar uma palavra com o livro tocando recomeça a leitura do trecho atual | H1.3: os trechos adiantados tinham sido gerados com o dicionário antigo |
| A7-10 | A prévia ("▶ Ouvir") roda fora do escopo da leitura: uma falha vira aviso, sem pôr o livro em erro; mostra "Preparando a voz…" na 1ª vez; usa a velocidade padrão; pede foco de áudio; para quando o livro começa a tocar | Uma falha na prévia travava o "Continuar" do livro |
| A7-11 | Perfil mostra também "Na biblioteca" | H2.4 |
| A7-12 | Tempo ouvido gravado a cada ~10 s e também na parada pelo timer e por erro | Perder no máximo ~10 s se o Android matar o app |
| A7-13 | Palavras normalizadas (acentos NFC, espaços simples); lista em ordem alfabética do português | EPUBs com acentos decompostos; "Élendel" junto do E |
| A7-14 | Barrinha do mini player isolada (só ela redesenha a cada segundo); TalkBack lê "rótulo: valor" e marca "hoje" no gráfico | Desempenho e acessibilidade |

## Técnica — UX 2.0 · Player em tela cheia, Perfil em grupos, leitura e capas reais (26/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| UX2-1 | Player é uma rota própria ("player") por cima das abas; a barra inferior tem 3 abas e some no Player e nos Detalhes abertos dele; ⌄ e o voltar do sistema minimizam | Decisão D1; o livro que toca ganha a tela inteira |
| UX2-2 | A tela Narração saiu: "Voz e velocidade" do livro é uma folha do Player (vale na hora); o padrão dos próximos livros é a sub-tela "Voz e velocidade padrão" do Perfil | Decisão D2 |
| UX2-3 | Livro sem texto (exemplo do Descubra) mostra um aviso em vez de abrir uma tela; o botão principal dele diz "Como ouvir este livro" | Sem a tela Narração, o toque precisa explicar o que fazer |
| UX2-4 | Perfil em grupos: Seu tempo ouvindo · Ouvir (voz padrão, Pronúncia) · App (Tema, Sobre e licenças) | Configuração fora do caminho de quem só quer ouvir |
| UX2-5 | Modo texto: topo compacto, "Aa" mostra o A−/A/A+, fonte Literata (SIL OFL, 2 pesos, ~100 KB) | Decisão D3 |
| UX2-6 | Capa do EPUB: `cover-image` → `meta name="cover"` → imagem da página de capa (`guide`) → imagem com "cover" no nome; lida em pedaços com limite de 10 MB (o tamanho declarado no ZIP pode mentir) | Decisão D4; cobre EPUB 2 e 3 |
| UX2-7 | Capa do PDF = 1ª página desenhada pelo leitor de PDF do próprio Android; TXT continua com a capa gerada | Decisão D4 |
| UX2-8 | Capa guardada em `books/<id>/cover.jpg`, reduzida já na leitura pelo lado maior (máx. 900 px, JPEG 85, ~100 KB); remover o livro apaga a capa junto | Memória e espaço; panoramas não estouram a memória |
| UX2-9 | Reimportar o mesmo arquivo num livro sem capa real só lê a capa (sem extrair o livro de novo), grava e mostra "Capa atualizada"; o progresso fica. Livro que já tem capa não é tocado | Livros importados antes do UX 2.0 ganham capa sem perder nada |
| UX2-10 | "Trocar capa" no menu ⋮ usa o seletor de fotos do sistema (sem pedir permissão), lê até 15 MB e grava no escopo do ViewModel | Funciona mesmo se o usuário sair da tela no meio |
| UX2-11 | As telas carregam a capa fora da thread principal, com cache em memória (24 MB) que começa com a imagem já carregada (sem piscar); o arquivo é conferido antes do cache | Rolagem fluida; livro removido não "ressuscita" a capa |
| UX2-12 | Notificação e tela de bloqueio usam a capa real reduzida a 384 px, lida uma vez por troca de capa e só no capítulo atual; trocar a capa atualiza a notificação | Limite de tamanho entre processos da sessão de mídia |
| UX2-13 | Tela baixa (< 640 dp), deitada ou letra grande do sistema (> 130%): o Player rola e o meio tem altura fixa | Os controles nunca ficam fora da tela |
| UX2-14 | Início: topo com minutos de hoje e sequência + botão "+"; cartão "Continue ouvindo" maior; banner de importar só enquanto não há livro importado | Mockup UX 2.0 |

## Técnica — BUG-01 · destaque do texto pulava um trecho ao pausar (30/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| BUG01-1 | `heard()` pula os trechos anteriores ao ponto de partida (nunca tocados nesta leitura) em vez de parar neles | Ao continuar do meio do capítulo, o trecho tocado não era encontrado e a tela usava a posição da esteira, um trecho à frente do alto-falante |
| BUG01-2 | Na pausa, a posição salva é a do trecho realmente ouvido | A esteira salva o trecho seguinte antes de ele tocar; reabrir o app não pula mais um pedaço |

## Produto e técnica — MEL-01 · Status de leitura (30/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| MEL01-1 | Status, um por livro: sem marca · Quero ler · Na fila · Lendo · Lido | Pedido do PO após o teste com usuários |
| MEL01-2 | "Lendo" e "Lido" são automáticos; "Lido" só ao terminar o livro todo (sem marcação manual) | Decisão do PO; o status reflete o que aconteceu de fato |
| MEL01-3 | "Quero ler" (lista de desejos, sem ordem) e "Na fila" (em ordem, com Subir/Descer) são manuais, pelo menu ⋮, e só para livros não começados; começar a ouvir leva a "Lendo" | Cada lista com uma função diferente |
| MEL01-4 | Ao terminar um livro, cartão "Próximo da fila" no Player e no Início; não começa sozinho | Quem dormiu ouvindo não leva susto |
| MEL01-5 | Cor + ícone + nome (nunca só cor): Lendo azul `#4F6BFF` · Na fila roxo `#7778F5` (com a posição) · Quero ler âmbar `#F2B544` · Lido verde `#3DBE8B`; ícone navy sobre a cor | Daltonismo, TalkBack e tema claro |
| MEL01-6 | Filtros: Todos · Lendo · Na fila · Quero ler · Lidos · Favoritos · categorias; "Na fila" mostra a ordem da fila | Pedido do PO |
| MEL01-7 | Banco v5: colunas `shelf` e `queueOrder` (migração 4→5, livros intactos) | Guardar as marcas manuais |
| MEL01-8 | "Lendo" vem da voz: a posição gravada pela leitura marca o livro como começado (abrir no Player sem dar play não conta); "Recomeçar" tira a marca | Revisão: abrir e sair tirava o livro da fila para sempre |
| MEL01-9 | Cartão "Próximo da fila" no Início só quando o livro do Player terminou; "Começar" abre e já toca | Revisão: o cartão aparecia no meio de outro livro |
| MEL01-10 | Operações da fila uma de cada vez, sempre com a lista atual do banco | Dois toques rápidos não repetem a posição |
| MEL01-11 | Etiqueta da capa no canto de baixo | No alto ficam autor e título das capas geradas |

## Técnica — BUG-02 · MEL-02 · título grudado e texto como no livro (30/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| BUG02-1 | Os trechos nunca juntam dois parágrafos do livro; os parágrafos vêm das linhas em branco do texto importado (não precisa reimportar) | O título "22" grudava na primeira frase, na tela e na voz |
| BUG02-2 | Título do capítulo: parágrafo curto (até 80 caracteres), sem pontuação final, entre os 3 primeiros do capítulo → trecho próprio, marcado como título | Fica separado e com pausa na voz |
| BUG02-3 | Parágrafo sem pontuação final seguido de um que começa com minúscula é a mesma frase (virada de página do PDF): junta | PDF quebra parágrafos nas páginas |
| BUG02-4 | Topo do Player mostra o capítulo como o livro chama ("22"), não a contagem do arquivo | "Capítulo 27 de 36" confundia quando o livro dizia 22 |
| MEL02-1 | Modo Texto em parágrafos, com recuo de primeira linha e o título centralizado na cor de destaque; o trecho que a voz lê fica marcado dentro do parágrafo | Leitura como no livro, acompanhando a voz |
| MEL02-2 | Tocar numa frase leva a leitura até ela; no TalkBack, cada parágrafo tem "Ouvir a partir deste parágrafo" | Mantém o toque do A6 |
| MEL02-3 | Texto alinhado à esquerda (sem justificar) | Justificar em tela de celular abre buracos entre palavras |
| BUG02-5 | TXT com um parágrafo por linha e PDF (título no começo da página, falas em linha nova) também viram parágrafos | Revisão: sem isso, a correção valia só para EPUB (PDFs novos; os já importados precisam reimportar) |
| BUG02-6 | Na primeira abertura da versão nova, as posições salvas são convertidas para a divisão nova de trechos (mesmo ponto do texto) | Sem isso, quem estava no meio de um capítulo voltaria alguns trechos |
| BUG02-7 | Título só no começo do capítulo (enquanto tudo antes também foi título); fala (travessão, aspas) nunca é título | Revisão: evitava falsos títulos |
| MEL02-4 | Parágrafo muito longo (página de PDF) vira mais de um bloco na tela | Desenho leve em celulares mais simples |

## Produto e técnica — A8 · preparação para publicar (30/11/2026)

| # | Decisão | Por quê |
|---|---|---|
| A8-1 | Teste fechado agora; abrir o código (GPL) ou trocar o espeak-ng decidido antes da loja aberta | Decisão D1 do PO |
| A8-2 | Conta pessoal na Play Store (CPF); 12 testadores por 14 dias antes da produção | Decisão D2 do PO |
| A8-3 | Backup só de banco e preferências; reimportar o mesmo arquivo devolve texto e capa a um livro restaurado, sem perder o progresso | Decisão D3; celular novo sem perder a biblioteca |
| A8-4 | Nome HubWise Books, identificador com.hubwise.books | Decisão D4 (definitivo após publicar) |
| A8-5 | Versão de loja com R8 (código otimizado e embaralhado); chave de upload e senhas só no computador do PO, fora do Git; Assinatura de apps do Google Play | Segurança e tamanho (108 MB → AAB de 92 MB) |
| A8-6 | Licenças completas no app (Sobre e licenças → toque no componente) | Obrigação das licenças Apache, MIT, ISC, OFL e GPL |
| A8-7 | Política de privacidade em hubwise.app.br/privacidade; contato suporte@hubwise.app.br | Exigência da Play Store |
| A8-8 | Risco R2 registrado: base lessac (licença de pesquisa) na voz Faber bloqueia a loja aberta até avaliação | Levantamento do spike A0 |
| A8-9 | Versões de teste com validade por data fixa (-PtesteAte=AAAA-MM-DD) | Teste com conhecidos até 05/12 |
| A8-10 | Livro restaurado sem texto nunca toca nem é marcado como lido; "Começar" da fila só abre o Player com a explicação | Revisão: evitava perder o progresso restaurado |
| A8-11 | Reimportação que falha ao extrair o texto mostra o erro de importação (não "capa atualizada") | Revisão |
| A8-12 | Licenças incluem o fork exato do espeak-ng (código-fonte), recursos do PdfBox (Liberation Sans, Adobe AFM), Guava, piper-phonemize e aviso de terceiros do onnxruntime | Revisão: obrigações de atribuição |
| A8-13 | Build de release avisa quando está sem a chave de upload | Evita enviar à loja um AAB assinado com a chave de teste |

## Técnica — BUG-03 · pausa fora de sincronia e voltar sozinho após notificação (02/12/2026)

| # | Decisão | Por quê |
|---|---|---|
| BUG03-1 | Pausar guarda o ponto exato e desliga o alto-falante; continuar recomeça dali num alto-falante novo, com o áudio já gerado (volta na hora) | Em alguns celulares (Xiaomi), pausar e retomar o mesmo alto-falante fazia a contagem pular e o texto ficava adiantado até o fim do capítulo |
| BUG03-2 | Posição tocada medida pelo carimbo de tempo do Android (considera o atraso do alto-falante) | Mais precisão no destaque e na barra |
| BUG03-3 | Ao continuar, recua ~2 s (pausa do usuário) ou ~1 s (notificação) | Pedido do PO; como Audible e Spotify |
| BUG03-4 | Notificação, mensagem ou áudio curto: pausa e volta sozinho; ligação, outro app tocando, fone tirado, timer ou pausa do usuário: fica pausado; interrupção de mais de 5 min não volta | Pedido do PO (como no Spotify) |

## Produto e técnica — MEL-03 · capítulos como no sumário do livro (02/12/2026)

| # | Decisão | Por quê |
|---|---|---|
| MEL03-1 | No EPUB, a lista de capítulos segue o sumário do próprio livro: página que não está no sumário continua o capítulo anterior (não vira capítulo novo) | Pedido do PO: o app mostrava 42 itens ("7. 1", "Vinte e oito anos depois" separado) onde o livro tem Prólogo, partes e capítulos 1–31 |
| MEL03-2 | Partes ("Primeira Parte", "Parte II", título curto em caixa alta sem texto) viram títulos de grupo; Prólogo, Epílogo, Post-Scriptum etc. ficam fora das partes | Mesma organização do sumário |
| MEL03-3 | Capa, créditos, dedicatória e epígrafe antes do 1º capítulo ficam em "Início do livro", recolhido; não contam no total de capítulos; livro nunca ouvido começa no 1º capítulo de verdade | Ninguém quer ouvir a ficha catalográfica |
| MEL03-4 | Título que é só número aparece como "Capítulo 1"; o topo do Player e a notificação mostram "Capítulo 1 · Primeira Parte"; a lista não numera mais por arquivo | Fim do "7. 1" |
| MEL03-5 | Sumário que cobre pouco do livro (ou não existe) mantém a divisão por arquivo de antes | Evita juntar o livro inteiro num capítulo só |
| MEL03-6 | Livros já importados se reorganizam ao importar o mesmo arquivo de novo; o ponto onde parou é levado para o mesmo lugar do texto (sem o texto antigo, pela proporção do livro) | Não perder progresso; o app não guarda o EPUB original |
| MEL03-7 | Durante a troca, o narrador larga o livro e não grava posição nele; o texto novo é preparado ao lado e só entra depois de o banco aceitar a divisão nova | Revisão: evitava gravar a posição antiga por cima da nova e texto desencontrado dos capítulos |
| MEL03-8 | Banco versão 6 (capítulo ganha parte e "início do livro") | Migração sem perda |

## Produto — MEL-05/06 · abas, nome e primeira abertura (10/12/2026)

| # | Decisão | Por quê |
|---|---|---|
| MEL05-1 | Aba "Quero ler" removida; Biblioteca fica Todos · Lendo · Na fila · Lidos (verde) · Favoritos | Pedido do PO: "Quero ler" e "Na fila" eram a mesma coisa; sem ela a aba Lidos aparece sem rolar |
| MEL05-2 | Livros que estavam em "Quero ler" vão uma vez para o fim da fila, na ordem de importação | Ninguém perde o que marcou |
| MEL06-1 | Nome opcional na primeira abertura ("Como podemos te chamar?"), editável no Perfil; saudação "Olá, nome!" ou só "Olá!" | O "Olá, Bruno!" era fixo para todos os testadores |
| MEL06-2 | Nome só no celular; cadastro com conta fica para quando houver plano premium | Conta exige servidor e muda a política de privacidade |
| MEL04-0 | Descubra escondido até ter catálogo com texto em ortografia atual; o app de verdade não cria mais livros de exemplo | As edições gratuitas estão na ortografia de 1899 (a voz pronunciaria errado) e os exemplos não tinham texto e mostravam progresso falso |

## Produto e técnica — Android 16 e nova tela Sobre (11/12/2026)

| # | Decisão | Por quê |
|---|---|---|
| PUB-1 | compileSdk/targetSdk 36 (Android 16); testes Robolectric seguem na API 35 | A Play exige API 36 para apps novos desde 31/08/2026 |
| PUB-2 | O AAB da loja é gerado e assinado no PC do PO, com a chave dele (nunca sai de lá) | Chave de envio da Play App Signing |
| SOBRE-1 | "Sobre e licenças" virou "Sobre": cartão do app, "Como tudo começou", privacidade em 3 linhas, links para política, suporte e licenças | Pedido do PO: a tela era técnica e poluída |
| SOBRE-2 | Lista de licenças em tela própria (obrigatória, fora do caminho principal) | Cumprir as licenças sem pesar na tela Sobre |
