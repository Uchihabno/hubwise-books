# Incremento 4 — Ouvir e ajustar (Player, mini-player, texto sincronizado e Perfil)

Status: construído em 23/11/2026, na branch `incremento-4` (sobre o Incremento 3), aguardando validação do PO.

## Histórias e critérios de aceite

### H10 · Ouvir um livro
- [x] Player com capa, título, autor e "Capítulo N de M · título do capítulo".
- [x] Barra de posição arrastável e controlável pelo teclado, com tempo decorrido e restante do capítulo.
- [x] Tempo restante do livro na velocidade atual.
- [x] Play/pause central grande; voltar 15 s e avançar 30 s (atravessando capítulos); capítulo anterior e próximo.
- [x] Sem livro carregado, o Player orienta a abrir a biblioteca.
- [x] Livro concluído: aviso e play recomeça do início.
- [x] Fica dito na tela que o áudio do livro é simulado (o tempo anda, sem som).

### H11 · Ajustar a escuta
- [x] Capítulos em sheet, com o atual destacado; tocar num capítulo começa nele.
- [x] Velocidade em sheet (6 posições); vale para o livro e fica salva.
- [x] Timer de desligamento: 15, 30, 45, 60 minutos ou fim do capítulo; a opção ativa aparece no botão; a reprodução pausa sozinha e o app avisa.
- [x] Favorito no topo do Player.
- [x] "Pausar entre capítulos" (Perfil) para a reprodução ao fim de cada capítulo.
- [x] Lembrete de pausa depois de 30 ou 60 minutos seguidos.

### H12 · Ler junto (texto sincronizado)
- [x] Botão no topo alterna Capa ⇄ Texto.
- [x] A frase atual fica destacada e visível; frases já lidas ficam mais claras.
- [x] Tocar numa frase leva o áudio até ela.
- [x] O texto de demonstração é identificado como resumo escrito para o protótipo; capítulos sem texto mostram um aviso.

### H13 · Continuar de qualquer tela
- [x] O tempo anda em qualquer aba, como num app de áudio.
- [x] Mini-player com progresso real do capítulo e play/pause sem sair da tela; abrir leva ao Player.
- [x] Posição gravada ao pausar, ao mudar posição/capítulo/velocidade, a cada 15 s, em pausas automáticas e ao minimizar; o "tick" de 1 s não grava (T4).

### H14 · Perfil
- [x] Estatísticas: tempo ouvido, livros na biblioteca, concluídos e em andamento.
- [x] Voz e velocidade padrão (com prévia), lembrete de pausa, pausar entre capítulos e tema — tudo salvo.
- [x] Privacidade (tudo no aparelho), armazenamento (uso real) e "Apagar dados e recomeçar" com confirmação.
- [x] Sobre: versão 0.1.0, slogan, créditos e licenças das vozes, e o que é simulado no protótipo.
