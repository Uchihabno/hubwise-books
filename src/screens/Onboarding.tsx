/* =============================================================
   TELA 02 — Onboarding (3 slides).
   - Avançar/Voltar, Pular, "Começar agora", pontos de progresso.
   - Gesto de arrastar para os lados e setas do teclado.
   - Aparece só na primeira utilização: ao concluir (ou pular),
     despachamos 'onboarding/complete', que é salvo na hora.
   ============================================================= */

import { useEffect, useRef, useState } from 'react';
import type { KeyboardEvent, PointerEvent } from 'react';
import { ArrowLeft, ArrowRight } from 'lucide-react';
import { Button, IconButton } from '../components/controls';
import { ArtPersonalize, ArtResume, ArtVoice } from './onboardingArt';
import './Onboarding.css';

const SLIDES = [
  {
    title: 'Seus livros ganham voz.',
    text: 'Importe livros em PDF, EPUB ou TXT e ouça o conteúdo narrado por voz sintética, no trânsito, na caminhada ou no sofá.',
    Art: ArtVoice,
  },
  {
    title: 'Uma experiência personalizada.',
    text: 'Escolha a voz que combina com você e ajuste a velocidade da narração, de 0.75x a 2x.',
    Art: ArtPersonalize,
  },
  {
    title: 'Continue de onde parou.',
    text: 'Seu progresso fica salvo automaticamente. Volte ao livro no capítulo e no trecho exatos em que parou.',
    Art: ArtResume,
  },
];

export function Onboarding({ onFinish }: { onFinish: () => void }) {
  const [index, setIndex] = useState(0);
  const [direction, setDirection] = useState<1 | -1>(1);
  const startX = useRef<number | null>(null);
  const isLast = index === SLIDES.length - 1;
  const footerRef = useRef<HTMLElement>(null);

  // 1.1 (M6): ao chegar no último slide, o botão "Avançar" some.
  // Se o foco estava nele (teclado/leitor de tela), levamos o foco
  // para "Começar agora" em vez de deixá-lo perdido na página.
  useEffect(() => {
    if (!isLast) return;
    if (document.activeElement === document.body || document.activeElement === null) {
      footerRef.current?.querySelector<HTMLButtonElement>('.btn--lg')?.focus();
    }
  }, [isLast]);
  const { title, text, Art } = SLIDES[index];

  const go = (next: number) => {
    if (next < 0 || next >= SLIDES.length) return;
    setDirection(next > index ? 1 : -1);
    setIndex(next);
  };

  const onPointerDown = (e: PointerEvent) => {
    startX.current = e.clientX;
  };
  const onPointerUp = (e: PointerEvent) => {
    if (startX.current === null) return;
    const dx = e.clientX - startX.current;
    startX.current = null;
    if (dx < -50) go(index + 1);
    if (dx > 50) go(index - 1);
  };
  const onKeyDown = (e: KeyboardEvent) => {
    if (e.key === 'ArrowRight') go(index + 1);
    if (e.key === 'ArrowLeft') go(index - 1);
  };

  return (
    <section className="onboarding" aria-roledescription="carrossel" aria-label="Apresentação do HubWise Books" onKeyDown={onKeyDown}>
      <header className="onboarding__top">
        <span className="t-caption c-3">
          {index + 1} de {SLIDES.length}
        </span>
        {!isLast && (
          <button type="button" className="onboarding__skip t-label" onClick={onFinish}>
            Pular
          </button>
        )}
      </header>

      <div className="onboarding__stage" onPointerDown={onPointerDown} onPointerUp={onPointerUp}>
        <div key={index} className={`onboarding__slide ${direction === 1 ? 'from-right' : 'from-left'}`}>
          <div className="onboarding__art">
            <Art />
          </div>
          {isLast && <p className="onboarding__kicker t-label">Seus livros, no seu ritmo.</p>}
          <h1 className="t-display">{title}</h1>
          <p className="t-body c-2">{text}</p>
        </div>
      </div>

      <footer className="onboarding__footer" ref={footerRef}>
        <div className="dots" role="tablist" aria-label="Slides">
          {SLIDES.map((s, i) => (
            <button
              key={s.title}
              type="button"
              role="tab"
              aria-selected={i === index}
              aria-label={`Slide ${i + 1}: ${s.title}`}
              className={`dots__dot ${i === index ? 'is-active' : ''}`}
              onClick={() => go(i)}
            />
          ))}
        </div>
        {isLast ? (
          <div className="onboarding__actions">
            <IconButton icon={ArrowLeft} label="Voltar" variant="tonal" className="onboarding__back" onClick={() => go(index - 1)} />
            <Button size="lg" block onClick={onFinish}>
              Começar agora
            </Button>
          </div>
        ) : (
          <div className="onboarding__actions">
            {/* 1.1 (UX): no 1º slide o "Voltar" fica invisível, mas ocupa o lugar,
                para o "Avançar" não mudar de posição entre os slides */}
            <Button
              variant="ghost"
              icon={ArrowLeft}
              onClick={() => go(index - 1)}
              disabled={index === 0}
              className={index === 0 ? 'is-invisible' : ''}
              aria-hidden={index === 0 || undefined}
            >
              Voltar
            </Button>
            <Button size="lg" iconRight={ArrowRight} onClick={() => go(index + 1)}>
              Avançar
            </Button>
          </div>
        )}
      </footer>
    </section>
  );
}
