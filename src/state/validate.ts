/* =============================================================
   Validação do dado salvo (Incremento 1.1 — achado B1).

   O que vem do armazenamento é tratado como "não confiável":
   pode estar corrompido, ser de uma versão antiga ou ter sido
   editado à mão. Regra: o app nunca quebra por causa dele.
   - Livro inválido → descartado (os válidos continuam).
   - Preferência inválida → volta ao valor padrão, campo a campo.
   - Posição de leitura fora do livro → volta ao início.
   - Livro carregado no player que não existe mais → player vazio.

   No Android, o papel é o mesmo das migrações e dos conversores
   do Room: dado que não bate com o modelo não chega às telas.
   ============================================================= */

import { CATEGORIES, SPEEDS } from '../types';
import type { Book, Chapter, CoverMotif, Prefs, VoiceId } from '../types';
import { DEFAULT_PREFS } from './initialState';

type Rec = Record<string, unknown>;

const isRec = (v: unknown): v is Rec => typeof v === 'object' && v !== null && !Array.isArray(v);
const isStr = (v: unknown): v is string => typeof v === 'string' && v.length > 0;
const isNum = (v: unknown): v is number => typeof v === 'number' && Number.isFinite(v) && v >= 0;
const oneOf = <T>(list: readonly T[], v: unknown): v is T => list.includes(v as T);

const VOICES: readonly VoiceId[] = ['santa', 'faber', 'cadu'];
const MOTIFS: readonly CoverMotif[] = ['arcs', 'lines', 'sun', 'waves'];

function toChapter(v: unknown): Chapter | null {
  if (!isRec(v) || !isStr(v.id) || !isStr(v.title) || !isNum(v.durationSec)) return null;
  return { id: v.id, title: v.title, durationSec: v.durationSec };
}

/** Devolve o livro limpo, ou null se ele não puder ser usado. */
export function toBook(v: unknown): Book | null {
  if (!isRec(v) || !isStr(v.id) || !isStr(v.title) || !isStr(v.author)) return null;
  if (!Array.isArray(v.chapters)) return null;
  const chapters = v.chapters.map(toChapter).filter((c): c is Chapter => c !== null);
  if (chapters.length === 0) return null; // sem capítulo não há o que ouvir

  const cover = isRec(v.cover) && isNum(v.cover.hue) && oneOf(MOTIFS, v.cover.motif)
    ? { hue: v.cover.hue, motif: v.cover.motif }
    : { hue: 240, motif: 'lines' as const };

  const pos = isRec(v.position) ? v.position : {};
  const chapterIndex = isNum(pos.chapterIndex) && pos.chapterIndex < chapters.length ? Math.floor(pos.chapterIndex) : 0;
  const sec = isNum(pos.sec) ? Math.min(pos.sec, chapters[chapterIndex].durationSec) : 0;

  return {
    id: v.id,
    title: v.title,
    author: v.author,
    category: oneOf(CATEGORIES, v.category) ? v.category : 'Literatura',
    format: oneOf(['PDF', 'EPUB', 'TXT'] as const, v.format) ? v.format : 'TXT',
    fileName: isStr(v.fileName) ? v.fileName : `${v.title}.txt`,
    fileSizeKb: isNum(v.fileSizeKb) ? v.fileSizeKb : 0,
    pages: isNum(v.pages) ? v.pages : 0,
    importedAt: isStr(v.importedAt) ? v.importedAt : new Date(0).toISOString(),
    cover,
    chapters,
    status: v.status === 'needs-narration' ? 'needs-narration' : 'ready',
    voice: oneOf(VOICES, v.voice) ? v.voice : DEFAULT_PREFS.defaultVoice,
    speed: oneOf(SPEEDS, v.speed) ? v.speed : 1,
    favorite: v.favorite === true,
    position: { chapterIndex, sec },
    lastPlayedAt: isStr(v.lastPlayedAt) ? v.lastPlayedAt : null,
    completed: v.completed === true,
  };
}

/** Cada preferência é conferida sozinha; a inválida volta ao padrão. */
export function toPrefs(v: unknown): Prefs {
  const p = isRec(v) ? v : {};
  const d = DEFAULT_PREFS;
  return {
    theme: oneOf(['dark', 'light'] as const, p.theme) ? p.theme : d.theme,
    defaultVoice: oneOf(VOICES, p.defaultVoice) ? p.defaultVoice : d.defaultVoice,
    defaultSpeed: oneOf(SPEEDS, p.defaultSpeed) ? p.defaultSpeed : d.defaultSpeed,
    language: oneOf(['pt-BR', 'en-US', 'es-ES'] as const, p.language) ? p.language : d.language,
    pauseBetweenChapters: typeof p.pauseBetweenChapters === 'boolean' ? p.pauseBetweenChapters : d.pauseBetweenChapters,
    readingBreak: oneOf(['off', '30', '60'] as const, p.readingBreak) ? p.readingBreak : d.readingBreak,
    narrationStyle: oneOf(['natural', 'expressiva', 'neutra'] as const, p.narrationStyle) ? p.narrationStyle : d.narrationStyle,
    libraryView: oneOf(['grid', 'list'] as const, p.libraryView) ? p.libraryView : d.libraryView,
    librarySort: oneOf(['recent', 'progress', 'title'] as const, p.librarySort) ? p.librarySort : d.librarySort,
    libraryFilter:
      p.libraryFilter === 'all' || p.libraryFilter === 'favorites' || oneOf(CATEGORIES, p.libraryFilter)
        ? p.libraryFilter
        : d.libraryFilter,
  };
}

/** Livros válidos, sem ids repetidos. */
export function toBooks(v: unknown): Book[] {
  if (!Array.isArray(v)) return [];
  const seen = new Set<string>();
  const out: Book[] = [];
  for (const raw of v) {
    const b = toBook(raw);
    if (b && !seen.has(b.id)) {
      seen.add(b.id);
      out.push(b);
    }
  }
  return out;
}
