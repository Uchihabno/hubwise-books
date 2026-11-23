/* =============================================================
   Prévia de voz com Web Speech API + fallback visual.

   - Usa a voz que o NAVEGADOR já tem (gratuita, local, sem rede).
   - Se não houver suporte, ou se o navegador ficar mudo, a prévia
     vira "simulada": a animação roda pelo tempo equivalente, sem som.
   - É só uma DEMONSTRAÇÃO de timbre. Nenhum arquivo de áudio é
     gerado. No Android, este papel será do TextToSpeech do sistema.
   ============================================================= */

import type { VoiceId } from '../types';

export type PreviewMode = 'voice' | 'simulated';

export interface PreviewHandle {
  /** resolve quando a prévia termina (ou é cancelada) */
  done: Promise<PreviewMode>;
  cancel: () => void;
}

/** Ajustes de tom/ritmo que diferenciam as 4 "vozes" sobre a voz do navegador. */
const PROFILES: Record<VoiceId, { rate: number; pitch: number; prefer: 'female' | 'male' | 'any' }> = {
  feminina: { rate: 1, pitch: 1.12, prefer: 'female' },
  masculina: { rate: 0.98, pitch: 0.82, prefer: 'male' },
  suave: { rate: 0.86, pitch: 1, prefer: 'female' },
  narrativa: { rate: 0.94, pitch: 0.95, prefer: 'any' },
};

const FEMALE_HINTS = ['female', 'feminina', 'luciana', 'francisca', 'maria', 'vitoria', 'vitória', 'helena', 'joana', 'fernanda'];
const MALE_HINTS = ['male', 'masculina', 'daniel', 'felipe', 'antonio', 'antônio', 'ricardo', 'duarte'];

export function isSpeechSupported(): boolean {
  try {
    return typeof window !== 'undefined' && 'speechSynthesis' in window && typeof SpeechSynthesisUtterance !== 'undefined';
  } catch {
    return false;
  }
}

/** As vozes carregam de forma assíncrona em alguns navegadores. */
function getPortugueseVoices(): SpeechSynthesisVoice[] {
  try {
    return window.speechSynthesis.getVoices().filter((v) => v.lang?.toLowerCase().startsWith('pt'));
  } catch {
    return [];
  }
}
if (isSpeechSupported()) {
  try {
    window.speechSynthesis.getVoices();
    window.speechSynthesis.addEventListener?.('voiceschanged', () => window.speechSynthesis.getVoices());
  } catch {
    /* sem suporte real: o fallback cuida */
  }
}

/** true quando o navegador tem ao menos uma voz em português */
export const hasPortugueseVoice = (): boolean => getPortugueseVoices().length > 0;

function pickVoice(prefer: 'female' | 'male' | 'any'): SpeechSynthesisVoice | null {
  const voices = getPortugueseVoices();
  if (!voices.length) return null;
  const br = voices.filter((v) => v.lang.toLowerCase() === 'pt-br');
  const pool = br.length ? br : voices;
  if (prefer === 'any') return pool[0];
  const hints = prefer === 'female' ? FEMALE_HINTS : MALE_HINTS;
  return pool.find((v) => hints.some((h) => v.name.toLowerCase().includes(h))) ?? pool[0];
}

function simulate(ms: number): PreviewHandle {
  let timer = 0;
  let finish: (m: PreviewMode) => void = () => {};
  const done = new Promise<PreviewMode>((resolve) => {
    finish = resolve;
    timer = window.setTimeout(() => resolve('simulated'), ms);
  });
  return {
    done,
    cancel: () => {
      window.clearTimeout(timer);
      finish('simulated');
    },
  };
}

export function previewVoice(text: string, voiceId: VoiceId, speed = 1): PreviewHandle {
  // tempo estimado de fala: usado pelo fallback e pelo "vigia"
  const estimatedMs = Math.min(7000, Math.max(2200, (text.length * 62) / speed));
  if (!isSpeechSupported()) return simulate(estimatedMs);

  try {
    const synth = window.speechSynthesis;
    synth.cancel(); // só uma prévia por vez
    const profile = PROFILES[voiceId];
    const utter = new SpeechSynthesisUtterance(text);
    utter.lang = 'pt-BR';
    const voice = pickVoice(profile.prefer);
    if (voice) utter.voice = voice;
    utter.rate = Math.min(2, Math.max(0.5, profile.rate * speed));
    utter.pitch = profile.pitch;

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

    // Vigia: alguns navegadores aceitam a fala mas ficam mudos.
    // Se não começar em 1,5 s, trocamos para a prévia simulada.
    const watchdog = window.setTimeout(() => {
      synth.cancel();
      fallback = simulate(estimatedMs);
      fallback.done.then(resolveDone);
    }, 1500);

    utter.onstart = () => window.clearTimeout(watchdog);
    utter.onend = () => {
      window.clearTimeout(watchdog);
      resolveDone('voice');
    };
    utter.onerror = () => {
      window.clearTimeout(watchdog);
      if (!fallback) resolveDone('simulated');
    };
    synth.speak(utter);

    return {
      done,
      cancel: () => {
        window.clearTimeout(watchdog);
        fallback?.cancel();
        try {
          synth.cancel();
        } catch {
          /* ignore */
        }
        resolveDone('voice');
      },
    };
  } catch {
    return simulate(estimatedMs);
  }
}
