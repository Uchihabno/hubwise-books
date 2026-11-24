/* =============================================================
   Ações: tudo que pode mudar o estado do app tem um nome aqui.
   As telas nunca alteram o estado diretamente — elas "despacham"
   uma ação, e o reducer decide como o estado muda.

   Equivalente no Android: os métodos públicos de um ViewModel
   (ex.: viewModel.completeOnboarding()).
   ============================================================= */

import type { AppState, Book, Prefs, SleepTimer, Speed, VoiceId } from '../types';

export type Action =
  | { type: 'onboarding/complete' }
  | { type: 'prefs/update'; patch: Partial<Prefs> }
  | { type: 'book/toggleFavorite'; bookId: string }
  | { type: 'demo/reset' }
  | { type: 'state/hydrate'; state: AppState }
  // Incremento 2 — Explorar
  | { type: 'book/update'; bookId: string; patch: Partial<Pick<Book, 'title' | 'author' | 'category'>> }
  | { type: 'book/remove'; bookId: string }
  | { type: 'book/add'; book: Book }
  | { type: 'book/restart'; bookId: string }
  /** carrega o livro no player; `chapterIndex` começa daquele capítulo; `at` = agora (ISO) */
  | { type: 'player/load'; bookId: string; at: string; chapterIndex?: number }
  // Incremento 3 — Criar
  /** grava voz e velocidade escolhidas e deixa o livro pronto para ouvir */
  | { type: 'book/setNarration'; bookId: string; voice: VoiceId; speed: Speed }
  // Incremento 4 — Ouvir e ajustar
  | { type: 'player/play' }
  | { type: 'player/pause' }
  /** 1 "batida" do relógio: `realSec` segundos de relógio (o áudio anda realSec × velocidade) */
  | { type: 'player/tick'; realSec: number }
  /** posição dentro do capítulo atual, em segundos de áudio */
  | { type: 'player/seek'; sec: number }
  /** pular para trás (negativo) ou para frente, atravessando capítulos */
  | { type: 'player/skip'; deltaSec: number }
  | { type: 'player/chapter'; index: number }
  | { type: 'player/setSpeed'; speed: Speed }
  | { type: 'player/sleep'; mode: SleepTimer['mode']; minutes?: number }
  /** não muda nada: só pede para gravar a posição (o relógio chama a cada 15 s) */
  | { type: 'player/checkpoint' };

/* -------------------------------------------------------------
   Política de persistência por ação (pedido do Bruno: gravar só
   em eventos relevantes, com debounce quando fizer sentido).
   - immediate: grava logo (mudança importante e rara)
   - debounced: agrupa várias mudanças seguidas numa gravação só
   - none: não dispara gravação (ex.: o "tick" de 1 s do player)
   ------------------------------------------------------------- */
export type PersistPolicy = 'none' | 'debounced' | 'immediate';

export const PERSIST_POLICY: Record<Action['type'], PersistPolicy> = {
  'onboarding/complete': 'immediate',
  'prefs/update': 'debounced',
  'book/toggleFavorite': 'debounced',
  'demo/reset': 'immediate',
  'state/hydrate': 'none',
  'book/update': 'immediate',
  'book/remove': 'immediate',
  'book/add': 'immediate',
  'book/restart': 'immediate',
  'player/load': 'immediate',
  'book/setNarration': 'immediate',
  'player/play': 'immediate',
  'player/pause': 'immediate',
  'player/tick': 'none', // a cada 1 s: NÃO grava (T4)
  'player/seek': 'debounced',
  'player/skip': 'debounced',
  'player/chapter': 'debounced',
  'player/setSpeed': 'debounced',
  'player/sleep': 'debounced',
  'player/checkpoint': 'debounced',
};

const RANK: Record<PersistPolicy, number> = { none: 0, debounced: 1, immediate: 2 };
/** Se várias ações chegam juntas, vale a mais forte. */
export const strongest = (a: PersistPolicy, b: PersistPolicy): PersistPolicy => (RANK[a] >= RANK[b] ? a : b);
