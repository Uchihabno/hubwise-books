/* =============================================================
   Livros de demonstração — todas obras em domínio público.
   - Capítulos: seleção dos primeiros capítulos reais de cada obra
     (o protótipo não precisa da obra inteira para validar a UX).
   - Durações e progresso: fictícios, mas coerentes com o tamanho.
   - Trechos de texto (texto sincronizado, Incremento 4): originais
     em domínio público. A Metamorfose usa tradução própria deste
     projeto, para não usar traduções publicadas com direitos.
   ============================================================= */

import type { Book, Chapter } from '../types';

const min = (m: number, s = 0) => m * 60 + s;

function chapters(bookId: string, list: Array<[string, number]>): Chapter[] {
  return list.map(([title, durationSec], i) => ({ id: `${bookId}-c${i + 1}`, title, durationSec }));
}

export const DEMO_BOOKS: Book[] = [
  {
    id: 'dom-casmurro',
    title: 'Dom Casmurro',
    author: 'Machado de Assis',
    category: 'Literatura',
    format: 'EPUB',
    fileName: 'dom-casmurro.epub',
    fileSizeKb: 412,
    pages: 256,
    importedAt: '2026-11-10T19:24:00-03:00',
    cover: { hue: 238, motif: 'arcs' },
    chapters: chapters('dom-casmurro', [
      ['I · Do título', min(4, 10)],
      ['II · Do livro', min(7, 35)],
      ['III · A denúncia', min(9, 20)],
      ['IV · Um dever amaríssimo', min(5, 45)],
      ['V · O agregado', min(8, 15)],
      ['VI · Tio Cosme', min(6, 50)],
      ['VII · D. Glória', min(9, 5)],
      ['VIII · É tempo!', min(3, 40)],
      ['IX · A ópera', min(11, 30)],
      ['X · Aceito a teoria', min(6, 25)],
    ]),
    status: 'ready',
    voice: 'narrativa',
    speed: 1.25,
    favorite: true,
    position: { chapterIndex: 3, sec: min(2, 30) },
    lastPlayedAt: '2026-11-22T22:10:00-03:00',
    completed: false,
  },
  {
    id: 'o-alienista',
    title: 'O Alienista',
    author: 'Machado de Assis',
    category: 'Ficção',
    format: 'PDF',
    fileName: 'o-alienista.pdf',
    fileSizeKb: 1840,
    pages: 96,
    importedAt: '2026-11-18T08:02:00-03:00',
    cover: { hue: 168, motif: 'lines' },
    chapters: chapters('o-alienista', [
      ['I · De como Itaguaí ganhou uma casa de orates', min(8, 40)],
      ['II · Torrentes de loucos', min(7, 10)],
      ['III · Deus sabe o que faz!', min(6, 55)],
      ['IV · Uma teoria nova', min(9, 30)],
      ['V · O terror', min(11, 5)],
      ['VI · A rebelião', min(8, 20)],
      ['VII · O inesperado', min(7, 45)],
      ['VIII · As angústias do boticário', min(6, 15)],
      ['IX · Dois lindos casos', min(5, 50)],
      ['X · A restauração', min(9, 10)],
      ['XI · O assombro de Itaguaí', min(4, 35)],
      ['XII · O final do § 4º', min(6, 0)],
      ['XIII · Plus ultra!', min(5, 25)],
    ]),
    status: 'ready',
    voice: 'masculina',
    speed: 1,
    favorite: false,
    position: { chapterIndex: 1, sec: min(3, 0) },
    lastPlayedAt: '2026-11-19T12:40:00-03:00',
    completed: false,
  },
  {
    id: 'a-metamorfose',
    title: 'A Metamorfose',
    author: 'Franz Kafka',
    category: 'Ficção',
    format: 'TXT',
    fileName: 'a-metamorfose.txt',
    fileSizeKb: 138,
    pages: 104,
    importedAt: '2026-10-28T21:15:00-03:00',
    cover: { hue: 24, motif: 'sun' },
    chapters: chapters('a-metamorfose', [
      ['Parte I', min(48, 20)],
      ['Parte II', min(52, 10)],
      ['Parte III', min(44, 35)],
    ]),
    status: 'ready',
    voice: 'feminina',
    speed: 1.5,
    favorite: true,
    position: { chapterIndex: 2, sec: min(44, 35) },
    lastPlayedAt: '2026-11-05T23:02:00-03:00',
    completed: true,
  },
  {
    id: 'memorias-postumas',
    title: 'Memórias Póstumas de Brás Cubas',
    author: 'Machado de Assis',
    category: 'Literatura',
    format: 'EPUB',
    fileName: 'memorias-postumas.epub',
    fileSizeKb: 506,
    pages: 288,
    importedAt: '2026-11-22T17:48:00-03:00',
    cover: { hue: 292, motif: 'waves' },
    chapters: chapters('memorias-postumas', [
      ['I · Óbito do autor', min(6, 40)],
      ['II · O emplasto', min(4, 55)],
      ['III · Genealogia', min(5, 30)],
      ['IV · A ideia fixa', min(6, 10)],
      ['V · Em que aparece a orelha de uma senhora', min(4, 20)],
      ['VI · Chimène, qui l’eût dit?', min(7, 5)],
      ['VII · O delírio', min(12, 40)],
      ['VIII · Razão contra sandice', min(3, 50)],
    ]),
    status: 'needs-narration',
    voice: 'narrativa',
    speed: 1,
    favorite: false,
    position: { chapterIndex: 0, sec: 0 },
    lastPlayedAt: null,
    completed: false,
  },
];

/** Trechos para o "texto sincronizado" — uma frase por item. */
export const BOOK_EXCERPTS: Record<string, string[]> = {
  'dom-casmurro': [
    'Uma noite destas, vindo da cidade para o Engenho Novo, encontrei no trem da Central um rapaz aqui do bairro, que eu conheço de vista e de chapéu.',
    'Cumprimentou-me, sentou-se ao pé de mim, falou da lua e dos ministros, e acabou recitando-me versos.',
    'A viagem era curta, e os versos pode ser que não fossem inteiramente maus.',
    'Sucedeu, porém, que, como eu estava cansado, fechei os olhos três ou quatro vezes; tanto bastou para que ele interrompesse a leitura e metesse os versos no bolso.',
  ],
  'o-alienista': [
    'As crônicas da vila de Itaguaí dizem que em tempos remotos vivera ali um certo médico, o Dr. Simão Bacamarte, filho da nobreza da terra e o maior dos médicos do Brasil, de Portugal e das Espanhas.',
    'Estudara em Coimbra e Pádua.',
    'Aos trinta e quatro anos regressou ao Brasil, não podendo el-rei alcançar dele que ficasse em Coimbra, regendo a universidade, ou em Lisboa, expedindo os negócios da monarquia.',
    '— A ciência, disse ele a Sua Majestade, é o meu emprego único; Itaguaí é o meu universo.',
  ],
  'a-metamorfose': [
    'Certa manhã, ao despertar de sonhos agitados, Gregor Samsa viu-se em sua cama transformado num inseto monstruoso.',
    'Estava deitado sobre as costas, duras como uma couraça, e, ao erguer um pouco a cabeça, avistou o ventre abaulado e castanho.',
    'As muitas pernas, lamentavelmente finas em comparação com o resto do corpo, agitavam-se desamparadas diante de seus olhos.',
    '— O que aconteceu comigo? — pensou. Não era um sonho.',
  ],
  'memorias-postumas': [
    'Algum tempo hesitei se devia abrir estas memórias pelo princípio ou pelo fim, isto é, se poria em primeiro lugar o meu nascimento ou a minha morte.',
    'Suposto o uso vulgar seja começar pelo nascimento, duas considerações me levaram a adotar diferente método.',
    'A primeira é que eu não sou propriamente um autor defunto, mas um defunto autor, para quem a campa foi outro berço.',
    'A segunda é que o escrito ficaria assim mais galante e mais novo.',
  ],
};
