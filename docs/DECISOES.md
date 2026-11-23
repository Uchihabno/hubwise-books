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
