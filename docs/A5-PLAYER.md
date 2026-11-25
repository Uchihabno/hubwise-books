# A5 · Player real — histórias, critérios e tarefas

**Meta:** ouvir como num app de audiobook de verdade, com a tela apagada, no fone e no carro, e com os controles que o protótipo validou.

**Base:**
- A voz Piper faber já lê o livro no celular, trecho a trecho, e guarda o trecho onde parou (A4b).
- O protótipo (`src/screens/Player.tsx` e `MiniPlayer.tsx`) define a tela:
  - capa, capítulo e barra de posição;
  - ◀ capítulo, −15 s, tocar/pausar, +30 s, capítulo ▶;
  - linha inferior com Capítulos, Velocidade e Timer;
  - mini player acima do menu.

## H1 · Ouvir com a tela apagada
1. A leitura continua com a tela apagada, com o app em segundo plano ou com outro app aberto.
2. Enquanto toca, há uma notificação do HubWise Books com a capa, o título, o capítulo e os botões ⏮ capítulo, tocar/pausar e ⏭ capítulo.
3. Os mesmos controles aparecem na tela de bloqueio.
4. Pausado há mais de 10 minutos, o app libera o celular: a notificação pode ser dispensada e "Ouvir" continua de onde parou.
5. Fechar o app pela lista de recentes enquanto está pausado encerra a leitura. Tocando, ela continua.

## H2 · Fone, Bluetooth e carro
1. O botão do fone ou do Bluetooth toca e pausa a leitura. O "próximo" e o "anterior" trocam de capítulo.
2. Tirar o fone ou desconectar o Bluetooth **pausa** a leitura, para a voz não sair no alto-falante de repente.
3. Os controles funcionam no Android Auto e no relógio, pelo caminho padrão do Android. Teste completo no carro fica fora do A5.

## H3 · Tela do Player (fiel ao protótipo)
1. Mostra capa, título, autor, "Capítulo X de Y · título" e a **barra de posição do capítulo**. A barra é arrastável e leva ao trecho mais próximo.
2. Tempo decorrido e restante do capítulo, e "faltam X no livro em 1.25x".
3. Controles: ◀ capítulo, **−15 s**, tocar/pausar (botão grande), **+30 s**, capítulo ▶.
4. Linha inferior:
   - **Capítulos:** lista para pular, com o atual marcado;
   - **Velocidade:** de 0.75x a 2.0x, valendo na hora;
   - **Timer.**
5. Botões no topo: Favorito e Detalhes do livro.
6. O botão "Ouvir de novo" aparece quando o livro termina.
7. Os botões têm nomes para o TalkBack ("Voltar 15 segundos", "Timer de desligamento: 30 min", e assim por diante).

## H4 · Mini player
1. Com um livro carregado, um mini player aparece acima do menu inferior em todas as abas, menos no Player. Ele mostra a capa, o título, o capítulo e tocar/pausar.
2. Tocar no mini player abre o Player.

## H5 · Timer de desligamento
1. As opções são: Desligado, 15, 30, 45 e 60 minutos, e Fim do capítulo.
2. Quando o tempo acaba, a leitura pausa. Se for "Fim do capítulo", pausa ao terminar o capítulo.
3. O Player mostra o tempo restante ("Pausa em 12:34"). O timer funciona com a tela apagada.

## H6 · Progresso confiável
1. A posição é salva a cada trecho, como no A4b, e também ao pausar.
2. Se o Android encerrar o app em segundo plano, a próxima abertura continua do trecho salvo.

## Pontos para o PO decidir

| # | Pergunta | Recomendação |
|---|---|---|
| D1 | Como a voz é gerada frase a frase, o −15 s e o +30 s pulam **trechos inteiros** até somar cerca de 15 ou 30 segundos. A precisão não é de segundos. Pode ser? | **Sim.** Ao voltar, a frase recomeça do início, o que fica até mais natural para ouvir. |
| D2 | A barra de posição é arrastável, mas leva ao **trecho mais próximo**, e o tempo mostrado é estimado. Pode ser? | **Sim.** O tempo exato de cada trecho só existe depois de gerado. |
| D3 | Tirar o fone pausa a leitura (H2.2)? | **Sim.** É o padrão do Spotify e do Audible. |
| D4 | Os botões do Android Auto e do relógio vêm "de graça" com a sessão de mídia padrão, mas o teste no carro fica fora do A5. Pode ser? | **Sim.** |

## Riscos

| # | Risco | Como tratar |
|---|---|---|
| R1 | Xiaomi/HyperOS mata apps em segundo plano de forma agressiva | Serviço de mídia em primeiro plano (o tipo certo para áudio). Se mesmo assim parar, o Player orienta a desligar a "economia de bateria" para o app. |
| R2 | Bateria: gerar voz consome CPU | O Piper usa ~20% do tempo real com 2 threads. Medir 30 min de leitura com a tela apagada no POCO. |
| R3 | Android 14+ exige declarar o tipo do serviço | Declarar `mediaPlayback` e as permissões de serviço em primeiro plano |

## Tarefas

| # | Tarefa |
|---|---|
| T1 | Serviço de mídia (Media3 `MediaSessionService`) com um `Player` que comanda o Narrator; notificação, tela de bloqueio, foco de áudio, "fone desconectado" |
| T2 | Narrator: pular trechos por tempo (−15/+30), ir para um trecho (barra), duração real dos trechos já tocados, salvar ao pausar |
| T3 | Timer de desligamento (minutos e fim do capítulo) dentro do serviço |
| T4 | Tela do Player do protótipo: barra, controles, folhas Capítulos/Velocidade/Timer, Favorito e Detalhes |
| T5 | Mini player acima do menu |
| T6 | Testes (Robolectric: comandos, timer, pulo por tempo, mini player) e capturas; medição de bateria no POCO |
