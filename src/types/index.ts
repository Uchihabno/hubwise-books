/* =============================================================
   Modelo de dados do protótipo.
   Estes tipos são o "contrato" entre telas, estado e dados.
   No Android, viram data classes Kotlin (e entidades Room).
   ============================================================= */

export type Category = 'Literatura' | 'Ficção' | 'Negócios' | 'Desenvolvimento Pessoal';
export const CATEGORIES: Category[] = ['Literatura', 'Ficção', 'Negócios', 'Desenvolvimento Pessoal'];

export type BookFormat = 'PDF' | 'EPUB' | 'TXT';

/** ready = narração configurada · needs-narration = importado, falta configurar a voz */
export type BookStatus = 'ready' | 'needs-narration';

/** Vozes neurais escolhidas pelo Bruno em 23/11/2026 (Kokoro e Piper, offline). */
export type VoiceId = 'santa' | 'faber' | 'cadu';

export const SPEEDS = [0.75, 1, 1.25, 1.5, 1.75, 2] as const;
export type Speed = (typeof SPEEDS)[number];

export type ThemeMode = 'dark' | 'light';
export type Language = 'pt-BR' | 'en-US' | 'es-ES';
export type NarrationStyle = 'natural' | 'expressiva' | 'neutra';
export type ReadingBreak = 'off' | '30' | '60';

export interface Chapter {
  id: string;
  title: string;
  /** duração estimada do capítulo em segundos, na velocidade 1.0x */
  durationSec: number;
}

/** Capas são geradas por código: cor (matiz) + um motivo gráfico. */
export type CoverMotif = 'arcs' | 'lines' | 'sun' | 'waves';
export interface CoverArt {
  hue: number;
  motif: CoverMotif;
}

export interface PlaybackPosition {
  chapterIndex: number;
  /** segundos decorridos dentro do capítulo atual */
  sec: number;
}

export interface Book {
  id: string;
  title: string;
  author: string;
  category: Category;
  format: BookFormat;
  fileName: string;
  fileSizeKb: number;
  pages: number;
  /** data de importação (ISO 8601) */
  importedAt: string;
  cover: CoverArt;
  chapters: Chapter[];
  status: BookStatus;
  voice: VoiceId;
  speed: Speed;
  favorite: boolean;
  position: PlaybackPosition;
  lastPlayedAt: string | null;
  completed: boolean;
}

/** Preferências da Biblioteca (Incremento 2) — ficam salvas */
export type LibraryView = 'grid' | 'list';
export type LibrarySort = 'recent' | 'progress' | 'title';
export type LibraryFilter = 'all' | 'favorites' | Category;

export interface Prefs {
  theme: ThemeMode;
  defaultVoice: VoiceId;
  defaultSpeed: Speed;
  language: Language;
  pauseBetweenChapters: boolean;
  readingBreak: ReadingBreak;
  narrationStyle: NarrationStyle;
  libraryView: LibraryView;
  librarySort: LibrarySort;
  libraryFilter: LibraryFilter;
}

export interface SleepTimer {
  mode: 'off' | 'minutes' | 'chapter';
  remainingSec: number;
  /** opção escolhida no modo "minutes" (15, 30, 45, 60) — só para marcar na tela */
  chosenMin?: number;
}

export interface PlayerState {
  /** livro carregado no player (mostra o mini-player quando não é null) */
  bookId: string | null;
  isPlaying: boolean;
  sleepTimer: SleepTimer;
}

export interface AppState {
  /** versão do formato salvo — muda quando o modelo muda (migração) */
  version: 1;
  onboardingDone: boolean;
  books: Book[];
  prefs: Prefs;
  player: PlayerState;
  stats: { listenedSec: number };
}
