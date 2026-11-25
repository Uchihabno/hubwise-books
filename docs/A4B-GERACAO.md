# A4b · Voz gerada no celular — histórias, critérios e tarefas

**Meta:** qualquer livro importado pode ser ouvido em voz alta, gerada no próprio celular e sem internet, a partir da primeira abertura do app.

**Base:**
- O teste das vozes (A0) mostrou que a voz **Piper faber, com 2 threads**, gera o áudio cerca de 5 vezes mais rápido que a fala (média de 0,21) e começa a falar em cerca de 1 segundo. O teste foi feito num POCO X6 Pro.
- A prévia de 24/11 validou a ideia com um livro real: Mistborn, com 36 capítulos.

**Decisões do PO já tomadas:**
- **Opção A agora.** O Piper faber gera e toca na hora. O Kokoro pm_santa (int8) vira a "voz premium", que prepara o capítulo antes de tocar. Ela fica para depois do A8.
- **A voz vem dentro do app.** O Piper faber vai no APK, e vozes melhores serão baixadas à parte no futuro.
- **Vozes melhores no futuro.** O app precisa de um catálogo de vozes preparado para receber novas vozes sem refazer o motor.

## H1 · A voz já vem no app
1. O Piper faber vai dentro do APK. Na primeira vez que o usuário ouve um livro, o app prepara a voz e mostra "Preparando a voz (só na primeira vez)…", com progresso. Isso leva poucos segundos.
2. Depois disso, a voz abre em cerca de 2 segundos e funciona sem internet.
3. Se faltar espaço no celular, o app avisa quanto precisa liberar (cerca de 80 MB).
4. O app não pede permissão de internet.

## H2 · Catálogo de vozes
1. A tela de Narração e o Perfil mostram as vozes **instaladas**. No A4b, a única é a **Faber**.
2. A **Santa** aparece como "Premium · em breve", com a amostra gravada para ouvir. Ela é a mesma voz Kokoro pm_santa do teste.
3. A **Cadu** sai da lista, porque foi reprovada na escuta. Livros que estavam com Santa ou Cadu passam para a Faber, sem perder a velocidade.
4. Cada voz tem no catálogo: nome, descrição, motor, tamanho e situação (instalada, premium ou em breve). Assim uma voz nova entra sem mudar o motor.

## H3 · Ouvir um livro
1. O botão "Ouvir" toca o livro a partir de onde parou, frase a frase. Ele passa sozinho para o próximo capítulo até o fim do livro.
2. Os controles são: Pausar/Continuar, Parar, e ◀ ▶ para trocar de capítulo. Os botões ficam desativados enquanto a voz prepara.
3. A velocidade escolhida para o livro (0.75x a 2.0x) muda o ritmo da fala, sem distorcer o tom.
4. Se outro app tocar som ou chegar uma ligação, a leitura pausa. Depois, o usuário toca em Continuar.
5. Trechos sem letras, como "* * *", não são lidos. Frases longas são divididas, para a voz começar logo.

## H4 · Continuar de onde parou
1. O app guarda a **frase** em que o usuário parou, e não só o capítulo.
2. Ao reabrir o app, ou o livro, a leitura recomeça na frase em que parou.
3. O progresso do livro (barra e "faltam X") avança conforme a leitura.
4. Ao terminar o último capítulo, o livro fica como concluído. "Ouvir de novo" recomeça do início.

## H5 · Livro pronto ao importar
1. Um livro importado já nasce **pronto para ouvir**, com a voz e a velocidade padrão. Não é mais preciso passar pela tela de Narração antes.
2. A tela de Narração continua disponível para trocar a velocidade e, no futuro, a voz.
3. Livros de exemplo, que não têm texto, mostram um aviso no lugar do botão Ouvir.

## H6 · Quando algo dá errado
1. Toda falha da voz vira mensagem clara na tela, e o app nunca fecha sozinho.
2. Mensagens previstas: voz não preparada, pouco espaço, áudio ocupado por outro app e capítulo sem texto.
3. Se o livro for removido enquanto toca, a leitura para sem erro.

## Fora do A4b

| Item | Vai para |
|---|---|
| Tocar com a tela apagada ou o app em segundo plano, controles na notificação e no fone, barra para avançar dentro do capítulo, timer para dormir | A5 · Player real |
| Ler junto com o texto, destacando a frase lida | A6 (a frase guardada no H4 já prepara isso) |
| Voz premium Santa (Kokoro int8), que prepara o capítulo antes de tocar e é baixada à parte | Incremento depois do A8 |
| Dicionário de pronúncia (nomes e palavras estrangeiras) | A6/A7 |

## Pontos para o PO decidir

| # | Pergunta | Recomendação |
|---|---|---|
| D1 | O livro importado já nasce pronto para ouvir (H5), sem obrigar a passar pela Narração? | **Sim.** Um passo a menos, já que a voz gera na hora. |
| D2 | A Santa aparece como "Premium · em breve" (H2)? | **Sim.** Mostra a evolução e testa o interesse. Ouvir a amostra é permitido. |
| D3 | Guardar a frase onde parou já no A4b (H4), e não só no A5? | **Sim.** Sem isso, ao reabrir, o livro volta para o começo do capítulo. Os capítulos do Mistborn têm uns 20 minutos. |

## Riscos

| # | Risco | Como tratar |
|---|---|---|
| R1 | O espeak-ng (fonemizador da voz) tem licença GPL-3.0 e passa a ir dentro do APK | Registrar agora; decidir no A8 entre código aberto, outro fonemizador ou parecer jurídico. Para uso pessoal, não há impedimento. |
| R2 | APK maior (cerca de 110 a 120 MB) | Aceito pelo PO. O limite da Play Store para o pacote base é 200 MB. |
| R3 | Aparelhos mais fracos que o POCO X6 Pro | O RTF de 0,21 deixa folga de cerca de 5 vezes. Medir num aparelho intermediário antes do A8. |

## Tarefas

| # | Tarefa |
|---|---|
| T1 | Voz no APK: Piper faber em assets, cópia para o armazenamento interno na primeira vez (com progresso e checagem de espaço) |
| T2 | Catálogo de vozes (`VoiceCatalog`): instalada / premium · em breve; migração Santa/Cadu → Faber (banco v3) |
| T3 | Motor `Narrator` oficial (a partir da prévia revisada): fila de frases, 2 threads, foco de áudio, erros como mensagem |
| T4 | Posição por frase: `Position` passa a guardar a frase; salvar a cada frase; retomar |
| T5 | Livro importado nasce pronto (H5); aviso para livro sem texto |
| T6 | Player: controles do H3, progresso real, "Ouvir de novo" |
| T7 | Narração e Perfil mostram o catálogo (Faber; Santa premium em breve) |
| T8 | Testes (Sentences, posição, migração, fluxos) e capturas; licenças da voz no Sobre |
