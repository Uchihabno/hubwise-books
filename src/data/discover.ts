/* =============================================================
   "Descubra" (Início): obras brasileiras em domínio público que o
   usuário pode adicionar à biblioteca com um toque.
   Entram como "Aguardando narração" — a escolha de voz é feita
   na tela de Narração (Incremento 3).
   ============================================================= */

import type { Book, Category, CoverArt } from '../types';

export interface DiscoverItem {
  id: string;
  title: string;
  author: string;
  year: number;
  category: Category;
  pages: number;
  cover: CoverArt;
  /** sinopse curta, escrita para este projeto */
  blurb: string;
  chapters: Array<[string, number]>;
}

const m = (min: number) => min * 60;

export const DISCOVER: DiscoverItem[] = [
  {
    id: 'quincas-borba',
    title: 'Quincas Borba',
    author: 'Machado de Assis',
    year: 1891,
    category: 'Literatura',
    pages: 304,
    cover: { hue: 28, motif: 'sun' },
    blurb: 'Rubião herda a fortuna de um filósofo excêntrico, e o cão que leva o nome dele, e parte para o Rio de Janeiro.',
    chapters: [['Capítulo I', m(6)], ['Capítulo II', m(5)], ['Capítulo III', m(7)], ['Capítulo IV', m(6)], ['Capítulo V', m(8)]],
  },
  {
    id: 'senhora',
    title: 'Senhora',
    author: 'José de Alencar',
    year: 1875,
    category: 'Literatura',
    pages: 272,
    cover: { hue: 330, motif: 'waves' },
    blurb: 'Aurélia, agora rica, decide "comprar" o marido que um dia a trocou por um dote maior.',
    chapters: [['Primeira parte · O preço', m(22)], ['Segunda parte · Quitação', m(25)], ['Terceira parte · Posse', m(24)], ['Quarta parte · Resgate', m(21)]],
  },
  {
    id: 'o-ateneu',
    title: 'O Ateneu',
    author: 'Raul Pompeia',
    year: 1888,
    category: 'Ficção',
    pages: 240,
    cover: { hue: 160, motif: 'lines' },
    blurb: 'Sérgio relembra os anos no internato mais prestigiado do Rio, onde descobre a vida longe de casa.',
    chapters: [['Capítulo I', m(18)], ['Capítulo II', m(20)], ['Capítulo III', m(16)], ['Capítulo IV', m(19)]],
  },
];

/** Transforma um item do Descubra num livro da biblioteca. `at` = agora (ISO). */
export function discoverToBook(item: DiscoverItem, at: string): Book {
  return {
    id: item.id,
    title: item.title,
    author: item.author,
    category: item.category,
    format: 'EPUB',
    fileName: `${item.id}.epub`,
    fileSizeKb: Math.round(item.pages * 1.6),
    pages: item.pages,
    importedAt: at,
    cover: item.cover,
    chapters: item.chapters.map(([title, durationSec], i) => ({ id: `${item.id}-c${i + 1}`, title, durationSec })),
    status: 'needs-narration',
    voice: 'santa',
    speed: 1,
    favorite: false,
    position: { chapterIndex: 0, sec: 0 },
    lastPlayedAt: null,
    completed: false,
  };
}
