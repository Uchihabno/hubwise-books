# Checagem final do protótipo contra o briefing do HubWise Books

Data: 23/11/2026 · Protótipo: Incrementos 1 a 4 (branch `incremento-4`).

## Funcionalidades principais

| Funcionalidade do briefing | No protótipo | Como será no Android |
|---|---|---|
| Importação de PDF, EPUB e TXT | Simulada: seletor com 3 livros e 4 casos de erro (Inc. 3) | Seletor do sistema e leitura real dos arquivos |
| Extração e organização do conteúdo | Simulada: 4 etapas com erros na etapa certa (Inc. 3) | Leitor de PDF/EPUB/TXT num Worker |
| Separação automática por capítulos | Simulada: capítulos no resumo e na lista (Inc. 3) | Sumário do EPUB; heurística para PDF/TXT |
| Conversão de texto em áudio (TTS) | Prévias reais gravadas com as vozes escolhidas; geração do livro simulada (Inc. 3) | sherpa-onnx no aparelho (spike do Kiro) |
| Seleção de vozes e velocidade | Real: Santa, Faber, Cadu; 6 velocidades; padrão no Perfil | Mesmo catálogo |
| Player com controles | Real (tempo simulado): play/pause, 15/30 s, capítulos, velocidade, timer (Inc. 4) | ExoPlayer + MediaSession |
| Biblioteca pessoal | Real: busca, filtros, ordenação, grade/lista, editar e remover (Inc. 2) | Room |
| Salvamento automático do progresso | Real: posição e preferências salvas em eventos (T4) | Room/DataStore |
| Reprodução em segundo plano | Parcial: o tempo anda em qualquer tela e o mini-player controla; o navegador não toca com o app fechado | Serviço de mídia em primeiro plano, controles na notificação e na tela de bloqueio |
| Interface intuitiva e responsiva | Moldura de celular no computador e tela cheia no celular, em pé ou deitado | Compose |

## Identidade visual

| Item | Situação |
|---|---|
| Nome HubWise Books e slogan | Splash "Conhecimento que acompanha você."; "Seus livros, no seu ritmo." no app |
| Paleta navy/azul/roxo, Montserrat embutida | Sim (tokens; contraste AA corrigido) |
| Dark mode como padrão, tema claro disponível | Sim |
| Ícone livro aberto + ondas | Sim (Splash) |
| Inspirado em Audible/Spotify/Kindle sem copiar | Layouts próprios, capas geradas por código |

## Qualidade

| Requisito | Situação |
|---|---|
| Nenhum botão sem ação | Atendido em todos os incrementos (revisões independentes) |
| Acessibilidade: alvos ≥ 44 px, foco, aria, contraste AA, reduzir movimento | Atendido; verificado por revisão e testes |
| App não quebra com dado salvo inválido | Validação campo a campo + tela de erro com restaurar (Inc. 1.1) |
| Funciona sem armazenamento e sem voz do navegador | Sim, com avisos |
| Honestidade sobre o que é simulado | Rodapés e Sobre dizem o que é simulado |
| Testes automatizados | 127 checagens de ponta a ponta nos 4 incrementos |

## O que fica para a Etapa 2 (Android)
- Ler arquivos de verdade e gerar o áudio no aparelho (riscos R1 a R6 em DECISOES.md).
- Reprodução real em segundo plano com notificação.
- Texto sincronizado com o texto original e o tempo real de cada frase.
