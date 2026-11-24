/* =============================================================
   Player (Incremento 4).
   Layout inspirado na referência 01: capa grande, capítulo "N de M",
   barra arrastável com tempo decorrido e restante, tempo restante do
   livro, botão central grande, voltar 15 s e avançar 30 s, e uma
   linha inferior com Capítulos, Velocidade e Timer.
   Alterna Capa ⇄ Texto (texto sincronizado de demonstração).
   O áudio do livro é simulado: o tempo anda, sem som.
   ============================================================= */

import { useEffect, useRef, useState } from 'react';
import {
  BookOpenText,
  Check,
  Gauge,
  Headphones,
  Heart,
  Image,
  Info,
  LibraryBig,
  ListOrdered,
  MoonStar,
  Pause,
  Play,
  RotateCcw,
  RotateCw,
  SkipBack,
  SkipForward,
} from 'lucide-react';
import { Button, IconButton } from '../components/controls';
import { EmptyState, TopBar } from '../components/layout';
import { ProgressSlider, SpeedStepper } from '../components/progress';
import { BottomSheet } from '../components/overlays';
import { Cover } from '../components/Cover';
import { useStore } from '../state/store';
import { useNav } from '../navigation/NavProvider';
import { remainingSec } from '../state/selectors';
import { formatClock, formatDuration, formatSpeed } from '../services/format';
import { sentenceAt, sentenceStarts, textFor } from '../data/bookTexts';
import { voiceById } from '../data/voices';
import type { SleepTimer } from '../types';
import { prefersReducedMotion } from '../features/motion';
import './Player.css';

type View = 'cover' | 'text';
type Sheet = 'chapters' | 'speed' | 'sleep' | null;

const SLEEP_OPTIONS: Array<{ label: string; mode: SleepTimer['mode']; minutes?: number }> = [
  { label: 'Desligado', mode: 'off' },
  { label: '15 minutos', mode: 'minutes', minutes: 15 },
  { label: '30 minutos', mode: 'minutes', minutes: 30 },
  { label: '45 minutos', mode: 'minutes', minutes: 45 },
  { label: '60 minutos', mode: 'minutes', minutes: 60 },
  { label: 'Fim do capítulo', mode: 'chapter' },
];

export function Player() {
  const { state, dispatch } = useStore();
  const { push, setTab } = useNav();
  const [view, setView] = useState<View>('cover');
  const [sheet, setSheet] = useState<Sheet>(null);
  const book = state.books.find((b) => b.id === state.player.bookId);
  const { isPlaying, sleepTimer } = state.player;

  if (!book) {
    return (
      <div className="screen-scroll enter-fade">
        <TopBar large title="Player" />
        <EmptyState
          icon={Headphones}
          title="Nada tocando agora"
          description="Escolha um livro na biblioteca e toque em Ouvir. Ele aparece aqui."
          action={
            <Button variant="tonal" size="sm" icon={LibraryBig} onClick={() => setTab('library')}>
              Abrir biblioteca
            </Button>
          }
        />
      </div>
    );
  }

  const ch = book.chapters[book.position.chapterIndex];
  const first = book.position.chapterIndex === 0;
  const last = book.position.chapterIndex === book.chapters.length - 1;
  const toggle = () => dispatch({ type: isPlaying ? 'player/pause' : 'player/play' });
  const sleepLabel =
    sleepTimer.mode === 'minutes'
      ? `${Math.ceil(sleepTimer.remainingSec / 60)} min`
      : sleepTimer.mode === 'chapter'
        ? 'Fim do cap.'
        : 'Timer';

  return (
    <div className="screen-scroll enter-fade">
      <TopBar
        title="Tocando agora"
        actions={
          <>
            <IconButton
              icon={view === 'cover' ? BookOpenText : Image}
              label={view === 'cover' ? 'Mostrar texto' : 'Mostrar capa'}
              onClick={() => setView(view === 'cover' ? 'text' : 'cover')}
            />
            <IconButton
              icon={Heart}
              label="Favorito"
              active={book.favorite}
              aria-pressed={book.favorite}
              onClick={() => dispatch({ type: 'book/toggleFavorite', bookId: book.id })}
            />
            <IconButton icon={Info} label="Detalhes do livro" onClick={() => push({ name: 'details', bookId: book.id })} />
          </>
        }
      />
      <div className="screen-pad player">
        {view === 'cover' ? (
          <div className="player__art">
            <Cover title={book.title} author={book.author} art={book.cover} width={176} />
          </div>
        ) : (
          <SyncedText bookId={book.id} chapterIndex={book.position.chapterIndex} durationSec={ch.durationSec} sec={book.position.sec} />
        )}

        <div className="player__info">
          <h1 className="t-title player__title">{book.title}</h1>
          <p className="t-body c-2">{book.author}</p>
          <p className="t-label player__chapter">
            Capítulo {book.position.chapterIndex + 1} de {book.chapters.length} · {ch.title}
          </p>
        </div>

        <ProgressSlider
          value={book.position.sec}
          max={ch.durationSec}
          onSeek={(sec) => dispatch({ type: 'player/seek', sec })}
          label={`Posição em ${ch.title}`}
        />
        <p className="t-caption c-2 player__left">
          {book.completed
            ? 'Livro concluído. Toque em play para ouvir de novo.'
            : `Faltam ${formatDuration(remainingSec(book) / book.speed)} no livro em ${formatSpeed(book.speed)}`}
        </p>

        <div className="player__controls">
          <IconButton
            icon={SkipBack}
            label="Capítulo anterior"
            disabled={first}
            onClick={() => dispatch({ type: 'player/chapter', index: book.position.chapterIndex - 1 })}
          />
          <button type="button" className="skipbtn" aria-label="Voltar 15 segundos" onClick={() => dispatch({ type: 'player/skip', deltaSec: -15 })}>
            <RotateCcw size={26} aria-hidden="true" />
            <span aria-hidden="true">15</span>
          </button>
          <button
            type="button"
            className="playbtn"
            aria-label={isPlaying ? 'Pausar' : 'Tocar'}
            aria-pressed={isPlaying}
            onClick={toggle}
          >
            {isPlaying ? <Pause size={34} fill="currentColor" /> : <Play size={34} fill="currentColor" className="playbtn__play" />}
          </button>
          <button type="button" className="skipbtn" aria-label="Avançar 30 segundos" onClick={() => dispatch({ type: 'player/skip', deltaSec: 30 })}>
            <RotateCw size={26} aria-hidden="true" />
            <span aria-hidden="true">30</span>
          </button>
          <IconButton
            icon={SkipForward}
            label="Próximo capítulo"
            disabled={last}
            onClick={() => dispatch({ type: 'player/chapter', index: book.position.chapterIndex + 1 })}
          />
        </div>

        <div className="player__tools">
          <button type="button" className="tool" onClick={() => setSheet('chapters')}>
            <ListOrdered size={20} aria-hidden="true" />
            <span className="t-caption">Capítulos</span>
          </button>
          <button type="button" className="tool" onClick={() => setSheet('speed')} aria-label={`Velocidade: ${formatSpeed(book.speed)}`}>
            <Gauge size={20} aria-hidden="true" />
            <span className="t-caption">{formatSpeed(book.speed)}</span>
          </button>
          <button
            type="button"
            className={`tool ${sleepTimer.mode !== 'off' ? 'is-on' : ''}`}
            onClick={() => setSheet('sleep')}
            aria-label={sleepTimer.mode === 'off' ? 'Timer de desligamento' : `Timer de desligamento: ${sleepLabel}`}
          >
            <MoonStar size={20} aria-hidden="true" />
            <span className="t-caption">{sleepLabel}</span>
          </button>
        </div>

        <p className="t-caption c-2 player__note">
          Voz {voiceById(book.voice).name} · Demonstração: o tempo avança, mas o áudio do livro é simulado.
        </p>
      </div>

      <BottomSheet open={sheet === 'chapters'} onClose={() => setSheet(null)} title="Capítulos" description={`${book.chapters.length} no total`}>
        <ol className="sheet-chapters">
          {book.chapters.map((c, i) => (
            <li key={c.id}>
              <button
                type="button"
                className={`sheet-chapter ${i === book.position.chapterIndex ? 'is-current' : ''}`}
                aria-current={i === book.position.chapterIndex ? 'true' : undefined}
                onClick={() => {
                  dispatch({ type: 'player/chapter', index: i });
                  setSheet(null);
                }}
              >
                <span className="t-body">{c.title}</span>
                <span className="t-caption c-2">{formatClock(c.durationSec)}</span>
              </button>
            </li>
          ))}
        </ol>
      </BottomSheet>

      <BottomSheet open={sheet === 'speed'} onClose={() => setSheet(null)} title="Velocidade" description="Vale para este livro.">
        <SpeedStepper value={book.speed} onChange={(speed) => dispatch({ type: 'player/setSpeed', speed })} />
      </BottomSheet>

      <BottomSheet open={sheet === 'sleep'} onClose={() => setSheet(null)} title="Timer de desligamento" description="A reprodução pausa sozinha.">
        <div className="action-list" role="radiogroup" aria-label="Timer de desligamento">
          {SLEEP_OPTIONS.map((o) => {
            const on = o.mode === sleepTimer.mode && (o.mode !== 'minutes' || o.minutes === sleepTimer.chosenMin);
            return (
              <button
                key={o.label}
                type="button"
                role="radio"
                aria-checked={on}
                className="action-row"
                onClick={() => {
                  dispatch({ type: 'player/sleep', mode: o.mode, minutes: o.minutes });
                  setSheet(null);
                }}
              >
                <span className="t-body sort-label">{o.label}</span>
                {on && <Check size={20} className="sort-check" aria-hidden="true" />}
              </button>
            );
          })}
          {sleepTimer.mode === 'minutes' && (
            <p className="t-caption c-2 sleep-left">Pausa em {formatClock(sleepTimer.remainingSec)}.</p>
          )}
        </div>
      </BottomSheet>
    </div>
  );
}

/** Texto sincronizado: destaca a frase atual e leva o áudio até a frase tocada. */
function SyncedText({ bookId, chapterIndex, durationSec, sec }: { bookId: string; chapterIndex: number; durationSec: number; sec: number }) {
  const { dispatch } = useStore();
  const sentences = textFor(bookId, chapterIndex);
  const starts = sentences ? sentenceStarts(sentences, durationSec) : [];
  const current = sentences ? sentenceAt(starts, sec) : -1;
  const currentRef = useRef<HTMLButtonElement>(null);

  // Mantém a frase atual visível (sem animação se o usuário pediu menos movimento)
  useEffect(() => {
    currentRef.current?.scrollIntoView({ block: 'nearest', behavior: prefersReducedMotion() ? 'auto' : 'smooth' });
  }, [current]);

  if (!sentences) {
    return (
      <div className="synced synced--empty">
        <p className="t-body c-2">O texto deste capítulo não está disponível nesta demonstração.</p>
        <p className="t-caption c-2">No app, o texto vem do próprio arquivo importado.</p>
      </div>
    );
  }
  return (
    <div className="synced" aria-label="Texto do capítulo">
      {sentences.map((s, i) => (
        <button
          key={i}
          ref={i === current ? currentRef : undefined}
          type="button"
          className={`synced__s ${i === current ? 'is-current' : i < current ? 'is-read' : ''}`}
          aria-current={i === current ? 'true' : undefined}
          onClick={() => dispatch({ type: 'player/seek', sec: starts[i] })}
        >
          {s}
        </button>
      ))}
      <p className="t-caption c-2 synced__note">Resumo de demonstração escrito para o protótipo, não é o texto original.</p>
    </div>
  );
}
