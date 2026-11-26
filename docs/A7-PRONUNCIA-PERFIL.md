# A7 · Pronúncia e Perfil — histórias, critérios e tarefas

**Meta:**
- A voz fala certo os nomes do livro.
- O Perfil mostra quanto você ouve.
- Os incômodos do uso diário são resolvidos.

**Base:**
- O A4b gera a voz no celular, frase a frase.
- No uso real com o Mistborn, nomes como "Wax", "Wayne", "Allomancia" e "Elendel" saem com pronúncia estranha, porque a voz lê como português.
- O Perfil hoje tem só tema, narração padrão e Sobre.

## H1 · Dicionário de pronúncia
1. Em **Perfil → Pronúncia**, você cadastra uma palavra e **como ela deve soar**, escrita do jeito que se fala. Exemplos: "Wax" → "Uéks", "Wayne" → "Uêin".
2. O botão **▶ Ouvir** fala a palavra com a voz do app antes de salvar, para você ajustar até ficar bom.
3. A troca vale para **todos os livros**, na hora. Se um livro estiver tocando, vale a partir do próximo trecho.
4. A troca vale para a **palavra inteira**, sem diferenciar maiúsculas: "Wax" troca "wax" e "WAX", mas não troca "Waxillium".
5. O **texto mostrado** no modo Texto continua o original. Só a fala muda.
6. É possível editar e apagar cada palavra. A lista fica em ordem alfabética, com busca quando passar de 10 itens.

## H2 · Estatísticas no Perfil
1. **Tempo ouvido:** hoje, nesta semana e no total. Conta só o áudio que **tocou de verdade**, e não o tempo de preparo.
2. **Gráfico dos últimos 7 dias**, em barras, com o tempo de cada dia.
3. **Sequência:** quantos dias seguidos você ouviu algo, com pelo menos 1 minuto por dia.
4. **Livros:** concluídos, em andamento e na biblioteca.
5. Tudo fica no celular, como o resto dos dados.

## H3 · Ajustes do uso diário
1. Os itens que você mandar no "diário de uso" até a validação entram aqui, se forem pequenos. Os grandes vão para a UX 2.0.
2. Já previstos:
   - o mini player mostra a barra fininha de progresso do capítulo, como no protótipo;
   - o fim de capítulo dá uma pausa curta, de cerca de 1 s, antes do próximo título, para separar os capítulos ao ouvir.

## Fora do A7

| Item | Vai para |
|---|---|
| Corrigir pronúncia tocando na palavra direto no modo Texto | UX 2.0 (precisa de seleção de palavra no texto) |
| Dicionário por livro, para nomes que só existem num livro | Depois, se o global incomodar |
| Meta diária e lembretes | Depois do MVP |
| Revisão de layout e experiência | UX 2.0 |

## Pontos para o PO decidir

| # | Pergunta | Recomendação |
|---|---|---|
| D1 | A pronúncia é ensinada **escrevendo como se fala** ("Uéks"), e não com símbolos fonéticos. Pode ser? | **Sim.** É simples e funciona com a voz Faber. |
| D2 | O dicionário é **um só para todos os livros**? | **Sim.** É mais simples. Por livro, só se o global incomodar. |
| D3 | As estatísticas contam só o áudio que **tocou de verdade**? | **Sim.** É o número honesto. |
| D4 | Pausa curta de ~1 s entre capítulos (H3.2)? | **Sim.** É o padrão de audiobooks. |

## Tarefas

| # | Tarefa |
|---|---|
| T1 | Banco v4: tabelas `pronunciations` (palavra, como falar) e `listening_days` (dia, segundos ouvidos) |
| T2 | Troca de pronúncia antes de gerar cada trecho (palavra inteira, sem diferenciar maiúsculas), sem mudar o texto mostrado |
| T3 | Tela Perfil → Pronúncia: lista, adicionar, editar, apagar, ▶ Ouvir (prévia com a voz do app) |
| T4 | Contagem do tempo ouvido pelo alto-falante (o mesmo relógio real da barra) |
| T5 | Estatísticas no Perfil: hoje/semana/total, gráfico de 7 dias, sequência, livros |
| T6 | Ajustes do H3 (barra no mini player, pausa entre capítulos e itens do diário) |
| T7 | Testes (troca de palavras, migração v4, contagem, telas) e capturas |
