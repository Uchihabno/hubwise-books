/* =============================================================
   Narração (Incremento 3).
   Escolha da voz (Santa, Faber, Cadu, com prévia gravada) e da
   velocidade. "Gerar audiobook" simula a geração, deixa o livro
   pronto, carrega no player e abre a aba Player.
   Opcional: usar a escolha como padrão dos próximos livros.
   No Android: a geração real roda no aparelho (sherpa-onnx), em
   segundo plano, capítulo por capítulo — ver o spike do Kiro.
   ============================================================= */

import { useEffect, useRef, useState } from 'react';
import { BookX, Sparkles } from 'lucide-react';
import { Button, Toggle } from '../components/controls';
import { EmptyState, TopBar } from '../components/layout';
import { ProgressBar, SpeedStepper } from '../components/progress';
import { useToast } from '../components/overlays';
import { Cover } from '../components/Cover';
import { VoiceCard } from '../components/VoiceCard';
import { useStore } from '../state/store';
import { useNav } from '../navigation/NavProvider';
import { useVoicePreview } from '../hooks/useVoicePreview';
import { VOICES, voiceById } from '../data/voices';
import { totalSec } from '../state/selectors';
import { formatDuration, formatSpeed } from '../services/format';
import { prefersReducedMotion } from '../features/motion';
import type { Speed, VoiceId } from '../types';
import './flow.css';

export function NarrationSetup({ bookId }: { bookId: string }) {
  const { state, dispatch } = useStore();
  const { back, setTab, registerOverlay } = useNav();
  const toast = useToast();
  const preview = useVoicePreview();
  const book = state.books.find((b) => b.id === bookId);

  // Livro já narrado: começa com a voz dele. Novo: com o padrão do usuário.
  const [voice, setVoice] = useState<VoiceId>(book?.status === 'ready' ? book.voice : state.prefs.defaultVoice);
  const [speed, setSpeed] = useState<Speed>(book?.status === 'ready' ? book.speed : state.prefs.defaultSpeed);
  const [asDefault, setAsDefault] = useState(false);
  const [generating, setGenerating] = useState<number | null>(null); // 0 a 1
  const timer = useRef<number | undefined>(undefined);
  const finished = useRef(false); // garante que o "pronto" acontece uma vez só
  // Revisão do Inc. 3: a escolha é "congelada" no toque em Gerar; mudar algo depois não vale
  const choice = useRef({ voice, speed, asDefault });
  const ctaRef = useRef<HTMLButtonElement>(null);
  const genRef = useRef<HTMLDivElement>(null);

  // Para a prévia ao sair da tela
  const stopPreview = preview.stop;
  useEffect(() => () => stopPreview(), [stopPreview]);

  // Geração simulada: a barra enche em ~2,4 s (0,6 s com "reduzir movimento")
  useEffect(() => {
    if (generating === null || !book) return;
    if (generating >= 1) {
      if (finished.current) return;
      finished.current = true;
      const { voice: v, speed: sp, asDefault: def } = choice.current;
      dispatch({ type: 'book/setNarration', bookId: book.id, voice: v, speed: sp });
      if (def) dispatch({ type: 'prefs/update', patch: { defaultVoice: v, defaultSpeed: sp } });
      dispatch({ type: 'player/load', bookId: book.id, at: new Date().toISOString() });
      toast(`Audiobook pronto: ${book.title}`, 'success');
      setTab('player');
      return;
    }
    const tick = prefersReducedMotion() ? 0.25 : 0.05;
    timer.current = window.setTimeout(() => setGenerating((g) => Math.min(1, (g ?? 0) + tick)), 120);
    return () => window.clearTimeout(timer.current);
  }, [generating, book, dispatch, setTab, toast]);

  // Durante a geração, o "voltar" cancela a geração (e não sai da tela)
  // (cancelar a geração não pede confirmação: nada é perdido e recomeçar é um toque — decisão T54)
  const isGenerating = generating !== null;
  useEffect(() => {
    if (!isGenerating) return;
    return registerOverlay(() => setGenerating(null));
  }, [isGenerating, registerOverlay]);

  // Foco acompanha o que está na tela: bloco de progresso ao gerar, botão ao cancelar
  const wasGenerating = useRef(false);
  useEffect(() => {
    if (isGenerating) window.setTimeout(() => genRef.current?.focus(), 0);
    else if (wasGenerating.current) window.setTimeout(() => ctaRef.current?.focus(), 0);
    wasGenerating.current = isGenerating;
  }, [isGenerating]);

  if (!book) {
    return (
      <div className="screen-scroll enter-push">
        <TopBar onBack={back} title="Narração" />
        <EmptyState icon={BookX} title="Livro não encontrado" description="Ele pode ter sido removido da biblioteca." />
      </div>
    );
  }

  const chapterNow = Math.min(book.chapters.length, Math.floor((generating ?? 0) * book.chapters.length) + 1);

  return (
    <div className="screen-scroll enter-push">
      <TopBar onBack={back} title="Narração" />
      <div className="screen-pad flow narration">
        <header className="narration__book">
          <Cover title={book.title} author={book.author} art={book.cover} width={64} showText={false} />
          <div>
            <p className="t-headline">{book.title}</p>
            <p className="t-caption c-2">
              {book.author} · {book.chapters.length} {book.chapters.length === 1 ? 'capítulo' : 'capítulos'}
            </p>
          </div>
        </header>

        <fieldset disabled={isGenerating} aria-label="Escolhas da narração">
        <h2 className="t-label flow__subtitle">Voz</h2>
        <div className="narration__voices" role="radiogroup" aria-label="Voz">
          {VOICES.map((v) => (
            <VoiceCard
              key={v.id}
              voice={v}
              selected={voice === v.id}
              previewing={preview.playingId === v.id}
              onSelect={() => setVoice(v.id)}
              onPreview={() => {
                dispatch({ type: 'player/pause' }); // a prévia não toca por cima do livro
                preview.toggle(v.id, speed);
              }}
            />
          ))}
        </div>
        <p className="t-caption c-2">
          {preview.lastMode === 'simulated'
            ? 'A prévia ficou só visual: o navegador não conseguiu tocar o áudio.'
            : 'Toque no ▶ para ouvir uma prévia gravada com a própria voz.'}
        </p>

        <h2 className="t-label flow__subtitle">Velocidade</h2>
        <SpeedStepper
          value={speed}
          onChange={(s) => {
            preview.stop(); // a prévia em andamento estava na velocidade antiga
            setSpeed(s);
          }}
        />
        <p className="t-caption c-2 narration__estimate">
          Duração estimada: {formatDuration(totalSec(book) / speed)} em {formatSpeed(speed)}
        </p>

        <Toggle
          label="Usar nos próximos livros"
          description={`Voz ${voiceById(voice).name} e ${formatSpeed(speed)} viram o padrão das próximas narrações.`}
          checked={asDefault}
          onChange={setAsDefault}
        />
        </fieldset>

        <div className="narration__cta">
          {generating === null ? (
            <Button
              ref={ctaRef}
              size="lg"
              block
              icon={Sparkles}
              onClick={() => {
                preview.stop();
                choice.current = { voice, speed, asDefault };
                setGenerating(0);
              }}
            >
              Gerar audiobook
            </Button>
          ) : (
            <div className="generating" role="status" aria-live="polite" ref={genRef} tabIndex={-1}>
              <p className="t-label">
                Gerando a narração · capítulo {chapterNow} de {book.chapters.length}
              </p>
              <ProgressBar value={generating} label="Progresso da geração" />
              <Button variant="ghost" size="sm" onClick={() => setGenerating(null)}>
                Cancelar
              </Button>
            </div>
          )}
          <p className="t-caption c-2 flow__note">Demonstração: a geração do áudio do livro é simulada.</p>
        </div>
      </div>
    </div>
  );
}
