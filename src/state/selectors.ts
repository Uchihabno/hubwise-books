/* =============================================================
   Seletores: perguntas sobre o estado, respondidas com funções puras.
   As telas não fazem contas — perguntam aqui. Assim a regra
   ("o que é progresso?", "o que aparece em Continue ouvindo?")
   fica num lugar só. No Android, isso vira funções do ViewModel
   ou propriedades derivadas no StateFlow.
   ============================================================= */

import type { Book, LibraryFilter, LibrarySort } from '../types';

/** data ISO → número (datas com fusos diferentes comparam certo) */
const time = (iso: string | null): number => (iso ? Date.parse(iso) || 0 : 0);

export const totalSec = (b: Book): number => b.chapters.reduce((s, c) => s + c.durationSec, 0);

/** segundos já ouvidos (concluído = tudo) */
export function listenedSec(b: Book): number {
  if (b.completed) return totalSec(b);
  const before = b.chapters.slice(0, b.position.chapterIndex).reduce((s, c) => s + c.durationSec, 0);
  return before + b.position.sec;
}

/** progresso de 0 a 1 */
export const progressOf = (b: Book): number => {
  const total = totalSec(b);
  return total > 0 ? Math.min(1, listenedSec(b) / total) : 0;
};

export const remainingSec = (b: Book): number => Math.max(0, totalSec(b) - listenedSec(b));

export const isStarted = (b: Book): boolean => b.completed || listenedSec(b) > 0;

/** progresso dentro do capítulo atual (mini-player) */
export function chapterProgress(b: Book): number {
  const ch = b.chapters[b.position.chapterIndex];
  return ch && ch.durationSec > 0 ? Math.min(1, b.position.sec / ch.durationSec) : 0;
}

export type ChapterState = 'done' | 'current' | 'todo';
export function chapterState(b: Book, index: number): ChapterState {
  if (b.completed || index < b.position.chapterIndex) return 'done';
  if (index === b.position.chapterIndex && isStarted(b)) return 'current';
  return 'todo';
}

/** Rótulo curto de situação, usado em cards e listas */
export function statusLabel(b: Book): string {
  if (b.status === 'needs-narration') return 'Aguardando narração';
  if (b.completed) return 'Concluído';
  if (!isStarted(b)) return 'Não iniciado';
  return `${Math.round(progressOf(b) * 100)}% ouvido`;
}

/** Continue ouvindo: começados, não concluídos, com narração — o mais recente primeiro */
export function continueListening(books: Book[]): Book[] {
  return books
    .filter((b) => b.status === 'ready' && !b.completed && isStarted(b) && b.lastPlayedAt)
    .sort((a, b) => time(b.lastPlayedAt) - time(a.lastPlayedAt));
}

/** Busca sem diferenciar maiúsculas nem acentos: "memorias" acha "Memórias" */
export const normalize = (s: string): string =>
  s
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase()
    .trim();

export function filterBooks(books: Book[], query: string, filter: LibraryFilter): Book[] {
  const q = normalize(query);
  return books.filter((b) => {
    if (filter === 'favorites' && !b.favorite) return false;
    if (filter !== 'all' && filter !== 'favorites' && b.category !== filter) return false;
    if (!q) return true;
    return normalize(b.title).includes(q) || normalize(b.author).includes(q);
  });
}

export function sortBooks(books: Book[], sort: LibrarySort): Book[] {
  const list = [...books];
  switch (sort) {
    case 'title':
      return list.sort((a, b) => a.title.localeCompare(b.title, 'pt-BR'));
    case 'progress': {
      // Em andamento primeiro (mais avançado no topo), depois não iniciados, concluídos por último
      const rank = (b: Book) => (b.completed ? 2 : isStarted(b) ? 0 : 1);
      return list.sort(
        (a, b) => rank(a) - rank(b) || progressOf(b) - progressOf(a) || a.title.localeCompare(b.title, 'pt-BR'),
      );
    }
    case 'recent':
      // mais recente entre "ouvido" e "importado"
      return list.sort((a, b) => time(b.lastPlayedAt ?? b.importedAt) - time(a.lastPlayedAt ?? a.importedAt));
  }
}
