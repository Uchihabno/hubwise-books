# A6 · Texto sincronizado — histórias, critérios e tarefas

**Meta:** ler junto com a voz. O Player mostra o texto do capítulo com o trecho que está sendo lido em destaque. Tocar num trecho leva a leitura até ele.

**Base:**
- O protótipo (`SyncedText` em `src/screens/Player.tsx`) define o comportamento:
  - o Player alterna entre Capa e Texto;
  - a frase atual fica destacada e as já lidas ficam mais apagadas;
  - a tela rola sozinha para mostrar a frase atual;
  - tocar numa frase leva o áudio até ela.
- O A4b já divide o capítulo em trechos, e o A5 já sabe pular para um trecho. Agora a tela passa a mostrar esses mesmos trechos.

## H1 · Alternar Capa e Texto
1. O Player ganha um botão no topo: "Mostrar texto" / "Mostrar capa".
2. No modo Texto, o texto do capítulo ocupa o lugar da capa. A barra, os controles e a linha de ferramentas continuam embaixo.
3. A escolha fica salva: ao reabrir o Player, ele volta no mesmo modo.

## H2 · Destaque do trecho atual
1. O trecho sendo lido fica destacado: fundo suave e texto mais forte. Os já lidos ficam mais apagados, e os seguintes ficam normais.
2. O destaque acompanha a voz trecho a trecho, inclusive com a tela apagada: ao voltar para a tela, o destaque está certo.
3. Parado ou pausado, o destaque fica no trecho salvo (onde a leitura continua).
4. O TalkBack lê o texto normalmente e anuncia qual trecho é o atual.

## H3 · Rolagem automática
1. A tela rola sozinha para manter o trecho atual visível.
2. Se o usuário rolar o texto com o dedo, a rolagem automática para. Aparece o botão **"Voltar ao trecho atual"**, que reativa a rolagem.
3. Com "remover animações" ligado no Android, a rolagem é sem animação.

## H4 · Tocar num trecho
1. Tocar num trecho leva a leitura até ele. Tocando, continua dali; parado, só muda a posição.
2. Isso vale para qualquer trecho do capítulo atual.

## H5 · Leitura confortável
1. Há três tamanhos de letra (A−, A, A+), escolhidos na própria tela de Texto e lembrados para todos os livros.
2. As cores seguem o tema claro ou escuro do app, e o espaçamento é confortável para leitura longa.

## Fora do A6

| Item | Vai para |
|---|---|
| Destacar **palavra por palavra** | Não previsto. A voz é gerada por trecho e não informa o tempo de cada palavra. |
| Dicionário de pronúncia (nomes do Mistborn, palavras estrangeiras) | A7 |
| Buscar no texto, marcadores, notas | Depois do MVP |

## Pontos para o PO decidir

| # | Pergunta | Recomendação |
|---|---|---|
| D1 | O destaque é por **trecho**: uma frase ou um grupo de frases curtas, de até ~280 caracteres, exatamente o que a voz lê de uma vez. Pode ser? | **Sim.** É o que o motor permite e segue o protótipo. |
| D2 | O texto mostrado é o **texto extraído** do arquivo, sem a formatação original (itálico, imagens, notas de rodapé). Pode ser? | **Sim.** É o que a voz lê. Mostrar o EPUB formatado seria outro produto (um leitor). |
| D3 | Três tamanhos de letra no A6, e ajustes de fonte e espaçamento mais finos no A7? | **Sim.** |

## Tarefas

| # | Tarefa |
|---|---|
| T1 | Texto do capítulo como lista de trechos, carregada fora da thread principal e reaproveitada da leitura |
| T2 | Modo Capa/Texto no Player (botão no topo, escolha salva nas preferências) |
| T3 | Lista de trechos com destaque (atual, lidos, seguintes), rolagem automática, "Voltar ao trecho atual" |
| T4 | Tocar num trecho leva até ele (reaproveita o pulo por trecho do A5) |
| T5 | Tamanho da letra (A−/A/A+) nas preferências |
| T6 | Testes (destaque, toque, rolagem, preferências) e capturas |
