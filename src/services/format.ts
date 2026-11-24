/* Funções puras de formatação (sem React) — fáceis de testar. */

/** 75 → "1:15" · 3725 → "1:02:05" */
export function formatClock(totalSec: number): string {
  const s = Math.max(0, Math.floor(totalSec));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const sec = String(s % 60).padStart(2, '0');
  return h > 0 ? `${h}:${String(m).padStart(2, '0')}:${sec}` : `${m}:${sec}`;
}

/** 5400 → "1h 30min" · 600 → "10min" */
export function formatDuration(totalSec: number): string {
  if (totalSec > 0 && totalSec < 60) return 'menos de 1 min';
  const totalMin = Math.max(0, Math.round(totalSec / 60));
  const h = Math.floor(totalMin / 60);
  const m = totalMin % 60;
  if (h === 0) return `${m}min`;
  return m === 0 ? `${h}h` : `${h}h ${m}min`;
}

/** 1.25 → "1.25x" (padrão de players) */
export const formatSpeed = (speed: number): string => `${Number.isInteger(speed) ? speed.toFixed(1) : speed}x`;

/** "2026-11-22T..." → "22 nov" */
export function formatShortDate(iso: string): string {
  try {
    return new Intl.DateTimeFormat('pt-BR', { day: 'numeric', month: 'short' }).format(new Date(iso)).replace('.', '');
  } catch {
    return iso.slice(0, 10);
  }
}

export const clamp = (v: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, v));
