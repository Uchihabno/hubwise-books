# HubWise Books — Plano da Etapa 2 (app Android)

Aprovado pelo PO (Bruno) em 23/11/2026. Versão editável e com diagramas: https://claude.ai/artifact/XuD96rjFEndYfDsVNNvTvD

A Etapa 2 transforma o protótipo validado num app Android real em **9 incrementos (A0 a A8)**. Cada um termina com algo instalável no celular e só começa com a aprovação do PO. O A0 é o teste das vozes que o Kiro está preparando. Ele decide se o áudio é gerado durante a escuta ou antes, em segundo plano.

O app final faz de verdade o que o protótipo simula:
- lê PDF, EPUB e TXT e separa os capítulos;
- gera a narração no próprio celular, com as vozes Santa, Faber e Cadu;
- toca em segundo plano, com controles na notificação;
- guarda tudo no aparelho e funciona sem internet.

## Arquitetura (3 camadas)

1. **Telas (Compose)**: mostram o estado e enviam as ações do usuário.
2. **ViewModels**: guardam as regras do produto. É a camada mais fácil de testar.
3. **Dados e serviços**: Room, DataStore, WorkManager, motor de voz e Media3.

As telas nunca falam direto com o banco nem com o motor de voz: elas pedem ao ViewModel, e ele decide. É o mesmo caminho do protótipo. Por isso as regras já validadas são reescritas em Kotlin, sem ser reinventadas: progresso, capítulos, timer e busca sem acento.

## Escolhas técnicas

| Parte | Escolha | Por quê | No protótipo era |
|---|---|---|---|
| Linguagem e telas | Kotlin + Jetpack Compose (Material 3) | Padrão atual do Android; telas declarativas, como no React | React + TypeScript |
| Estado das telas | ViewModel + StateFlow | O estado não se perde ao girar a tela; mesmo fluxo de ações do protótipo | Context + useReducer |
| Navegação | Navigation Compose | Abas, pilha e voltar | NavProvider próprio |
| Biblioteca e progresso | Room | Livros, capítulos e posição com migrações | localStorage `hwb:v1` |
| Preferências | DataStore | Configurações pequenas | prefs no localStorage |
| Tarefas longas | WorkManager | Importar e gerar continuam com o app fechado | timers simulados |
| Voz | sherpa-onnx (Apache 2.0) + Santa, Faber, Cadu | Vozes neurais offline, sem custo por uso | amostras gravadas |
| Reprodução | Media3 (ExoPlayer + MediaSession) | Segundo plano, notificação, Bluetooth, tela de bloqueio | relógio simulado |
| EPUB | ZIP + jsoup (MIT) | O sumário dá os capítulos | arquivos de exemplo |
| PDF | PdfBox-Android (Apache 2.0) | Extrai o texto | arquivos de exemplo |
| Injeção de dependências | Manual (`AppContainer`) | Mais fácil de entender; o Hilt pode vir depois | — |
| Testes | JUnit (regras) + testes de UI do Compose | As regras do reducer viram testes unitários | Playwright |

Exceção conhecida: o espeak-ng é GPL-3.0 (risco R1).

## Roadmap

| Inc. | Nome | Meta |
|---|---|---|
| A0 | Teste das vozes (Kiro) | Decidir com medições se as vozes rodam bem no celular |
| A1 | Fundação Android | App instalável com a cara do HubWise Books |
| A2 | Biblioteca e Detalhes | Explorar a biblioteca com dados reais do banco |
| A3 | Importação real | Arquivo do celular vira livro com capítulos |
| A4 | Motor de voz | A4a: escolha da narração ✅ · A4b: voz Piper faber gerada no celular, embutida no app (decisão A0) |
| A5 | Player real | Ouvir como num app de audiobook de verdade |
| A6 | Texto sincronizado real | Ler junto com o texto original |
| A7 | Perfil e acabamento | Pronto para uso diário |
| A8 | Preparação para publicar | Licenças, privacidade, loja e teste fechado |
| V1 | Voz premium Santa | Kokoro int8 baixado à parte; prepara o capítulo em segundo plano antes de tocar (decisão A0-2) |

Só o A4 depende de outra frente: ele espera o resultado do A0. O A1 começa em paralelo.

## Riscos

| # | Risco | Tratado em | Como |
|---|---|---|---|
| R1 | Licença GPL-3.0 do espeak-ng | A0 (registro) e A8 (decisão) | Código aberto, outro fonemizador ou parecer jurídico |
| R2 | Licença do modelo-base da voz Faber | A0 | Confirmar na fonte; créditos no Sobre |
| R3 | Velocidade de geração no celular | A0 → A4 | Gerar trechos à frente ou capítulos antes |
| R4 | Tamanho do app (~430 MB com as 3 vozes) | A0 → A4 | Uma voz embutida e as outras baixadas sob demanda; testar o Kokoro int8 |
| R5 | Sem voz feminina de qualidade | Depois do MVP | Vozes premium na nuvem como plano pago |
| R6 | Pronúncia de nomes e palavras estrangeiras | A4 e A6 | Dicionário de pronúncia editável |

## Decisões aprovadas (23/11/2026)

1. **Um módulo só**, organizado em pastas por camada. Dividir em vários módulos fica para quando o app crescer.
2. **Injeção de dependências manual** (`AppContainer`), sem Hilt.
3. **O código Android fica em `android/app/`**, neste mesmo repositório, ao lado do protótipo e do teste das vozes.
4. **Quem escreve o código:** o Claude escreve e revisa. O Kiro pode assumir incrementos inteiros, sempre numa branch própria e com revisão antes de juntar. O PO instala e valida no celular ao fim de cada incremento.
5. **Ordem:** o A1 começa em paralelo ao A0.
