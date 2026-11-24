# A3 · Importação real — histórias, critérios e tarefas

Meta: transformar um arquivo do celular (PDF, EPUB ou TXT) num livro da biblioteca, com capítulos e texto prontos para a narração do A4.

Fora do escopo do A3:
- Escolher a voz e gerar o áudio: entra no A4. O livro importado fica "Aguardando narração".
- Ler PDF escaneado (OCR): não faz parte do MVP. O app avisa.
- Livros com DRM: não podem ser lidos legalmente. O app avisa.

## H1 · Escolher um arquivo
1. "Importar livro" (na Início e no + da Biblioteca) abre a tela Importar, com a explicação e o botão "Selecionar arquivo".
2. O botão abre o seletor de arquivos do Android, que mostra só PDF, EPUB e TXT.
3. Se o arquivo escolhido não for de um desses formatos, aparece o erro "Formato não suportado".

## H2 · Acompanhar o processamento
1. A tela Processando mostra o nome do arquivo, a barra de progresso e 4 etapas: Lendo o arquivo, Extraindo o texto, Separando os capítulos e Preparando a biblioteca.
2. A importação continua se o app for minimizado (WorkManager).
3. "Cancelar" e o voltar do sistema pedem confirmação. Ao confirmar, o livro não entra na biblioteca.

## H3 · Ler de verdade cada formato
1. **TXT:** acentos corretos em UTF-8 e em arquivos antigos do Windows. Os capítulos são encontrados por títulos como "Capítulo I", "CAPÍTULO 2" ou "Parte III". Sem títulos, o texto é dividido em partes de tamanho parecido.
2. **EPUB:** título e autor vêm do próprio livro. Os capítulos seguem a ordem de leitura, com os nomes do sumário quando existem.
3. **PDF:** os capítulos vêm dos marcadores do PDF, ou de títulos no texto, ou de blocos de páginas. O título e o autor vêm das propriedades do arquivo, quando existem.
4. O texto de cada capítulo fica guardado no aparelho para a narração (A4).
5. A duração estimada é calculada pelo número de palavras (cerca de 150 palavras por minuto em 1x).

## H4 · Entender os erros
| Situação | Título | O que fazer |
|---|---|---|
| Formato diferente | Formato não suportado | Salvar em PDF, EPUB ou TXT |
| Arquivo quebrado | Não foi possível abrir o arquivo | Baixar de novo |
| Sem texto | Arquivo sem texto | Conferir se é o arquivo certo |
| PDF de imagens | PDF sem texto selecionável | Usar uma versão com texto |
| EPUB com DRM | Livro protegido | Usar um arquivo sem proteção |

Cada erro tem o botão "Escolher outro arquivo".

## H5 · Ver o resultado
1. Ao terminar, aparece "Livro importado", com capa, título, autor, número de capítulos, páginas e duração estimada.
2. O livro já está na biblioteca como "Aguardando narração". As ações são "Configurar narração" (avisa o A4) e "Ver detalhes".
3. Se o mesmo arquivo já tiver sido importado, aparece "Este livro já está na sua biblioteca", com "Abrir livro".
4. Remover um livro importado apaga também o texto guardado dele.

## Tarefas
| # | Tarefa |
|---|---|
| T1 | Leitores de TXT, EPUB (ZIP + jsoup) e PDF (PdfBox-Android), com erros tipados |
| T2 | Separação em capítulos e estimativa de duração (Kotlin puro, testada) |
| T3 | Banco versão 2: coluna `sourceHash` (detectar duplicata) com migração 1→2 testada |
| T4 | Guardar o texto dos capítulos em arquivos do app; apagar junto ao remover |
| T5 | `ImportWorker` (WorkManager) com progresso por etapa e cancelamento |
| T6 | Telas Importar e Processando, com resultado, erros e duplicata; rotas na Início e na Biblioteca |
| T7 | Testes de leitores, migração, worker e fluxo de telas; arquivos de exemplo para o PO testar no celular |
