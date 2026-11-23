/* =============================================================
   Toca a amostra gravada de uma voz do produto.

   - A velocidade escolhida vale na prévia (playbackRate), sem
     mudar o tom da voz (preservesPitch).
   - Se o navegador não conseguir tocar áudio (bloqueio, formato,
     iframe restrito), a prévia vira "simulada": a animação roda
     pelo tempo equivalente e nada quebra.
   No Android, a prévia chamará o motor (sherpa-onnx) com a frase
   de exemplo — não haverá arquivo gravado.
   ============================================================= */

import { simulate } from './speech';
import type { PreviewHandle, PreviewMode } from './speech';

export function playSample(url: string, speed = 1, label: string | null = null): PreviewHandle {
  const estimatedMs = 6000 / speed;
  let audio: HTMLAudioElement;
  try {
    audio = new Audio(url);
  } catch {
    return simulate(estimatedMs);
  }
  audio.preservesPitch = true;
  audio.playbackRate = speed;

  let settled = false;
  let fallback: PreviewHandle | null = null;
  let resolveDone: (m: PreviewMode) => void = () => {};
  const done = new Promise<PreviewMode>((resolve) => {
    resolveDone = (m) => {
      if (!settled) {
        settled = true;
        resolve(m);
      }
    };
  });
  const toSimulated = () => {
    if (fallback || settled) return;
    audio.pause();
    fallback = simulate(estimatedMs);
    fallback.done.then(resolveDone);
  };

  // Vigia: se o áudio não começar em 1,5 s, a prévia vira simulada
  const watchdog = window.setTimeout(toSimulated, 1500);
  audio.addEventListener('playing', () => window.clearTimeout(watchdog));
  audio.addEventListener('ended', () => resolveDone('voice'));
  audio.addEventListener('error', () => {
    window.clearTimeout(watchdog);
    toSimulated();
  });
  audio.play().catch(() => {
    window.clearTimeout(watchdog);
    toSimulated();
  });

  return {
    voiceName: label,
    done,
    cancel: () => {
      window.clearTimeout(watchdog);
      fallback?.cancel();
      audio.pause();
      resolveDone('voice');
    },
  };
}
