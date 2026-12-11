package com.hubwise.books.importer

/*
 * Modelo da importação (A3). Os leitores de cada formato devolvem um
 * ExtractedBook; os problemas viram ImportException com um tipo que a
 * tela sabe explicar (mesmos textos do protótipo, data/importCatalog.ts).
 */

/** Um capítulo como saiu do arquivo: título e texto corrido. */
data class RawChapter(val title: String, val text: String, val part: String? = null, val front: Boolean = false)

/** O que foi possível ler do arquivo. */
data class ExtractedBook(
    val title: String?,
    val author: String?,
    val chapters: List<RawChapter>,
    /** páginas reais (PDF) ou null para estimar pelo número de palavras */
    val pages: Int?,
    /** UX 2.0: imagem da capa (EPUB: a capa do arquivo; PDF: a 1ª página), se houver */
    val cover: ByteArray? = null,
)

enum class ImportErrorKind(val title: String, val message: String) {
    UNSUPPORTED(
        "Formato não suportado",
        "O HubWise Books lê arquivos PDF, EPUB e TXT. Salve o documento em um desses formatos e tente de novo.",
    ),
    CORRUPTED(
        "Não foi possível abrir o arquivo",
        "O arquivo parece estar corrompido ou incompleto. Baixe o livro de novo e tente outra vez.",
    ),
    EMPTY(
        "Arquivo sem texto",
        "Não encontramos texto neste arquivo. Confira se é o arquivo certo e tente de novo.",
    ),
    SCANNED(
        "PDF sem texto selecionável",
        "Este PDF é formado por imagens (como um documento escaneado), então não há texto para narrar. Use uma versão do livro com texto.",
    ),
    PROTECTED(
        "Arquivo protegido",
        "Este arquivo está protegido (por senha ou contra cópia) e não pode ser lido pelo app. Use uma versão sem proteção.",
    ),
    TOO_LARGE(
        "Arquivo grande demais",
        "O HubWise Books lê arquivos de até 100 MB. Tente uma versão mais leve do livro (sem imagens, por exemplo).",
    ),
    NOT_OPENED(
        "Não foi possível abrir o arquivo",
        "O celular não liberou a leitura deste arquivo. Se ele estiver na nuvem, baixe-o primeiro e tente de novo.",
    ),
}

class ImportException(val kind: ImportErrorKind, cause: Throwable? = null) : Exception(kind.title, cause)

enum class BookFileFormat { PDF, EPUB, TXT }
