/* =============================================================
   Arquivos do seletor de demonstração (Incremento 3).

   No navegador não lemos arquivos de verdade: o "seletor" mostra
   7 arquivos fictícios. 3 são livros em domínio público que viram
   audiobooks; 4 disparam, cada um, um erro que o app real precisa
   tratar. No Android, o seletor será o do sistema (Storage Access
   Framework) e estes erros virão da leitura real do arquivo.
   ============================================================= */

import type { Book, BookFormat, Category, CoverArt } from '../types';

/** Em qual etapa o arquivo falha (null = não falha) */
export type ImportError =
  | { kind: 'unsupported'; atStep: 0 } // recusado já na seleção
  | { kind: 'empty'; atStep: 1 } // descoberto ao extrair o texto
  | { kind: 'corrupted'; atStep: 0 } // descoberto ao abrir o arquivo
  | { kind: 'scanned'; atStep: 1 }; // PDF sem texto (só imagens), também ao extrair

export interface ImportFile {
  id: string;
  fileName: string;
  /** extensão mostrada no ícone ("DOCX" não é aceita) */
  ext: string;
  sizeKb: number;
  error: ImportError | null;
  /** o livro que o arquivo vira (só nos válidos) */
  book?: {
    id: string;
    title: string;
    author: string;
    year: number;
    category: Category;
    format: BookFormat;
    pages: number;
    cover: CoverArt;
    chapters: string[];
  };
}

/** 1 → "I", 33 → "XXXIII" */
function toRoman(n: number): string {
  const table: Array<[number, string]> = [[40, 'XL'], [10, 'X'], [9, 'IX'], [5, 'V'], [4, 'IV'], [1, 'I']];
  let out = '';
  for (const [v, s] of table) {
    while (n >= v) {
      out += s;
      n -= v;
    }
  }
  return out;
}
const romanos = (n: number) => Array.from({ length: n }, (_, i) => `Capítulo ${toRoman(i + 1)}`);

export const IMPORT_FILES: ImportFile[] = [
  {
    id: 'o-cortico',
    fileName: 'O Cortiço - Aluísio Azevedo.epub',
    ext: 'EPUB',
    sizeKb: 412,
    error: null,
    book: {
      id: 'o-cortico',
      title: 'O Cortiço',
      author: 'Aluísio Azevedo',
      year: 1890,
      category: 'Literatura',
      format: 'EPUB',
      pages: 248,
      cover: { hue: 18, motif: 'lines' },
      chapters: romanos(23),
    },
  },
  {
    id: 'iracema',
    fileName: 'Iracema.pdf',
    ext: 'PDF',
    sizeKb: 1890,
    error: null,
    book: {
      id: 'iracema',
      title: 'Iracema',
      author: 'José de Alencar',
      year: 1865,
      category: 'Literatura',
      format: 'PDF',
      pages: 132,
      cover: { hue: 140, motif: 'waves' },
      chapters: romanos(33),
    },
  },
  {
    id: 'a-cartomante',
    fileName: 'a-cartomante.txt',
    ext: 'TXT',
    sizeKb: 38,
    error: null,
    book: {
      id: 'a-cartomante',
      title: 'A Cartomante',
      author: 'Machado de Assis',
      year: 1884,
      category: 'Ficção',
      format: 'TXT',
      pages: 14,
      cover: { hue: 275, motif: 'sun' },
      chapters: ['Parte 1', 'Parte 2', 'Parte 3'],
    },
  },
  { id: 'relatorio-docx', fileName: 'Relatório anual.docx', ext: 'DOCX', sizeKb: 256, error: { kind: 'unsupported', atStep: 0 } },
  { id: 'notas-vazias', fileName: 'anotações.txt', ext: 'TXT', sizeKb: 0, error: { kind: 'empty', atStep: 1 } },
  { id: 'epub-corrompido', fileName: 'Guia de viagem.epub', ext: 'EPUB', sizeKb: 3120, error: { kind: 'corrupted', atStep: 0 } },
  { id: 'pdf-escaneado', fileName: 'Contrato escaneado.pdf', ext: 'PDF', sizeKb: 8840, error: { kind: 'scanned', atStep: 1 } },
];

export const importFileById = (id: string) => IMPORT_FILES.find((f) => f.id === id);

/** Mensagens de erro: o que aconteceu + o que fazer. */
export const ERROR_COPY: Record<ImportError['kind'], { title: string; message: string }> = {
  unsupported: {
    title: 'Formato não suportado',
    message: 'O HubWise Books lê arquivos PDF, EPUB e TXT. Salve o documento em um desses formatos e tente de novo.',
  },
  empty: {
    title: 'Arquivo sem texto',
    message: 'Este arquivo TXT está vazio. Confira se é o arquivo certo e tente de novo.',
  },
  corrupted: {
    title: 'Não foi possível abrir o arquivo',
    message: 'O EPUB parece estar corrompido ou incompleto. Baixe o livro de novo e tente outra vez.',
  },
  scanned: {
    title: 'PDF sem texto selecionável',
    message:
      'Este PDF é formado por imagens (como um documento escaneado), então não há texto para narrar. Use uma versão do livro com texto.',
  },
};

/** Etapas do processamento (Processamento mostra 4) */
export const PROCESS_STEPS = ['Lendo o arquivo', 'Extraindo o texto', 'Separando os capítulos', 'Preparando a biblioteca'] as const;

/** Duração estimada de narração: ~1,1 min por página em 1x, distribuída entre os capítulos */
export function fileToBook(file: ImportFile, at: string, voice: Book['voice'], speed: Book['speed']): Book | null {
  const b = file.book;
  if (!b) return null;
  const totalSec = Math.round(b.pages * 66);
  const per = Math.max(60, Math.round(totalSec / b.chapters.length));
  return {
    id: b.id,
    title: b.title,
    author: b.author,
    category: b.category,
    format: b.format,
    fileName: file.fileName,
    fileSizeKb: file.sizeKb,
    pages: b.pages,
    importedAt: at,
    cover: b.cover,
    // pequena variação por capítulo para não ficarem todos iguais
    chapters: b.chapters.map((title, i) => ({ id: `${b.id}-c${i + 1}`, title, durationSec: Math.round(per * (0.85 + ((i * 37) % 30) / 100)) })),
    status: 'needs-narration',
    voice,
    speed,
    favorite: false,
    position: { chapterIndex: 0, sec: 0 },
    lastPlayedAt: null,
    completed: false,
  };
}
