/* =============================================================
   Componentes de progresso:
   - ProgressBar: só exibe (cards, biblioteca).
   - ProgressSlider: barra do player — arrastar, tocar e teclado.
   - SpeedStepper: régua de velocidade 0.75x → 2.0x.
   ============================================================= */

import { useRef, useState } from 'react';
import type { KeyboardEvent, PointerEvent } from 'react';
import { SPEEDS } from '../types';
import type { Speed } from '../types';
import { clamp, formatClock, formatSpeed } from '../services/format';
import './progress.css';

/* ---------------- ProgressBar ---------------- */
export function ProgressBar({ value, label, thin }: { value: number; label?: string; thin?: boolean }) {
  const pct = Math.round(clamp(value, 0, 1) * 100);
  return (
    <div
      className={`pbar ${thin ? 'pbar--thin' : ''}`}
      role="progressbar"
      aria-valuemin={0}
      aria-valuemax={100}
      aria-valuenow={pct}
      aria-label={label}
    >
      <span className="pbar__fill" style={{ width: `${pct}%` }} />
    </div>
  );
}

/* ---------------- ProgressSlider ---------------- */
interface SliderProps {
  /** posição atual em segundos */
  value: number;
  /** duração total em segundos */
  max: number;
  /** chamado ao soltar (ou a cada tecla) com a nova posição */
  onSeek: (sec: number) => void;
  label: string;
  /** passo do teclado em segundos */
  step?: number;
}

export function ProgressSlider({ value, max, onSeek, label, step = 15 }: SliderProps) {
  const trackRef = useRef<HTMLDivElement>(null);
  // Enquanto arrasta, mostramos a posição "provisória" sem mexer no estado global
  const [dragSec, setDragSec] = useState<number | null>(null);
  const shown = dragSec ?? value;
  const ratio = max > 0 ? clamp(shown / max, 0, 1) : 0;

  const secFromPointer = (clientX: number) => {
    const rect = trackRef.current?.getBoundingClientRect();
    if (!rect || rect.width === 0) return 0;
    return clamp((clientX - rect.left) / rect.width, 0, 1) * max;
  };

  const onPointerDown = (e: PointerEvent<HTMLDivElement>) => {
    e.currentTarget.setPointerCapture(e.pointerId);
    setDragSec(secFromPointer(e.clientX));
  };
  const onPointerMove = (e: PointerEvent<HTMLDivElement>) => {
    if (dragSec !== null) setDragSec(secFromPointer(e.clientX));
  };
  const onPointerUp = (e: PointerEvent<HTMLDivElement>) => {
    if (dragSec === null) return;
    onSeek(secFromPointer(e.clientX));
    setDragSec(null);
  };

  const onKeyDown = (e: KeyboardEvent<HTMLDivElement>) => {
    const map: Record<string, number> = {
      ArrowRight: value + step,
      ArrowUp: value + step,
      ArrowLeft: value - step,
      ArrowDown: value - step,
      Home: 0,
      End: max,
    };
    if (e.key in map) {
      e.preventDefault();
      onSeek(clamp(map[e.key], 0, max));
    }
  };

  return (
    <div className="pslider">
      <div
        ref={trackRef}
        className={`pslider__track ${dragSec !== null ? 'is-dragging' : ''}`}
        role="slider"
        tabIndex={0}
        aria-label={label}
        aria-valuemin={0}
        aria-valuemax={Math.round(max)}
        aria-valuenow={Math.round(shown)}
        aria-valuetext={`${formatClock(shown)} de ${formatClock(max)}`}
        onPointerDown={onPointerDown}
        onPointerMove={onPointerMove}
        onPointerUp={onPointerUp}
        onPointerCancel={() => setDragSec(null)}
        onKeyDown={onKeyDown}
      >
        <span className="pslider__rail">
          <span className="pslider__fill" style={{ width: `${ratio * 100}%` }} />
        </span>
        <span className="pslider__thumb" style={{ left: `${ratio * 100}%` }} />
      </div>
      <div className="pslider__times t-caption">
        <span>{formatClock(shown)}</span>
        <span>-{formatClock(max - shown)}</span>
      </div>
    </div>
  );
}

/* ---------------- SpeedStepper ---------------- */
export function SpeedStepper({ value, onChange }: { value: Speed; onChange: (s: Speed) => void }) {
  const index = SPEEDS.indexOf(value);
  const pct = (index / (SPEEDS.length - 1)) * 100;
  return (
    <div className="speed">
      <div className="speed__value" aria-live="polite">
        <span className="t-display">{formatSpeed(value)}</span>
        <span className="t-caption c-2">{value === 1 ? 'Velocidade normal' : value < 1 ? 'Mais devagar' : 'Mais rápido'}</span>
      </div>
      <div className="speed__track" role="radiogroup" aria-label="Velocidade da narração">
        <span className="speed__rail">
          <span className="speed__fill" style={{ width: `${pct}%` }} />
        </span>
        {SPEEDS.map((s) => (
          <button
            key={s}
            type="button"
            role="radio"
            aria-checked={s === value}
            aria-label={formatSpeed(s)}
            className={`speed__stop ${s === value ? 'is-active' : ''} ${s < value ? 'is-passed' : ''}`}
            onClick={() => onChange(s)}
          >
            <span className="speed__dot" />
            <span className="speed__label">{formatSpeed(s)}</span>
          </button>
        ))}
      </div>
    </div>
  );
}
