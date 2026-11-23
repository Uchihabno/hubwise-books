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
  /** nome da voz do aparelho usada (null quando simulada) */
  voiceName: string | null;
  /** resolve quando a prévia termina (ou é cancelada) */
  done: Promise<PreviewMode>;
  cancel: () => void;
}

/*
 * Por que a voz soava mal (revisão de 23/11/2026):
 * 1. O app pegava a PRIMEIRA voz em português do aparelho — muitas
 *    vezes a mais antiga e robótica (ex.: "Microsoft Maria Desktop").
 * 2. Para imitar 4 vozes, mexia no tom (pitch 0,82 a 1,12) da MESMA
 *    voz. Isso distorce o som (efeito "voz de robô/esquilo").
 *
 * Agora: escolhemos a MELHOR voz disponível (as neurais/naturais
 * primeiro), usamos vozes diferentes quando o aparelho tem, e nunca
 * distorcemos o tom. Só o ritmo muda um pouco entre os perfis.
 */
const PROFILES: Record<VoiceId, { rate: number }> = {
  feminina: { rate: 1 },
  masculina: { rate: 1 },
  suave: { rate: 0.9 },
  narrativa: { rate: 0.95 },
};

// Nomes das vozes em português mais comuns (Edge/Azure, Chrome/Google, Apple)
const FEMALE_HINTS = ['female', 'google português do brasil', 'feminina', 'francisca', 'thalita', 'brenda', 'elza', 'giovanna', 'leila', 'leticia', 'letícia',
  'manuela', 'yara', 'luciana', 'maria', 'vitoria', 'vitória', 'helena', 'joana', 'fernanda', 'camila', 'raquel', 'catarina'];
const MALE_HINTS = ['male', 'masculina', 'antonio', 'antônio', 'donato', 'fabio', 'fábio', 'humberto', 'julio', 'júlio',
  'nicolau', 'valerio', 'valério', 'daniel', 'felipe', 'ricardo', 'duarte', 'thiago'];

const gender = (v: SpeechSynthesisVoice): 'female' | 'male' | 'unknown' => {
  const n = v.name.toLowerCase();
  // "female" contém "male": por isso checamos o feminino primeiro
  if (FEMALE_HINTS.some((h) => n.includes(h))) return 'female';
  if (MALE_HINTS.some((h) => n.includes(h))) return 'male';
  return 'unknown';
};

/** Nota de qualidade: vozes neurais/naturais no topo, sintetizadores antigos no fim. */
export function voiceScore(v: SpeechSynthesisVoice): number {
  const n = v.name.toLowerCase();
  let score = 0;
  if (/natural|neural|online|premium|enhanced|aprimorad|wavenet|studio/.test(n)) score += 100;
  if (n.includes('google')) score += 60;
  if (v.lang?.toLowerCase().replace('_', '-') === 'pt-br') score += 20;
  if (!v.localService) score += 10; // vozes da nuvem costumam ser melhores
  if (/espeak|compact|desktop/.test(n)) score -= 80;
  return score;
}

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
    return window.speechSynthesis
      .getVoices()
      .filter((v) => v.lang?.toLowerCase().startsWith('pt'))
      .sort((a, b) => voiceScore(b) - voiceScore(a)); // melhor primeiro
  } catch {
    return [];
  }
}
if (isSpeechSupported()) {
  try {
    window.speechSynthesis.getVoices();
  } catch {
    /* sem suporte real: o fallback cuida */
  }
}

/** Avisa quando a lista de vozes do aparelho muda (ela chega atrasada em alguns navegadores). */
export function onVoicesChanged(cb: () => void): () => void {
  if (!isSpeechSupported()) return () => {};
  try {
    window.speechSynthesis.addEventListener('voiceschanged', cb);
    return () => window.speechSynthesis.removeEventListener('voiceschanged', cb);
  } catch {
    return () => {};
  }
}

export interface DeviceVoiceInfo {
  /** quantas vozes em português o aparelho tem */
  count: number;
  /** a melhor delas (nome), ou null */
  bestName: string | null;
  /** true quando a melhor voz é neural/natural (soa humana) */
  natural: boolean;
}

export function getDeviceVoiceInfo(): DeviceVoiceInfo {
  const voices = getPortugueseVoices();
  const best = voices[0] ?? null;
  return { count: voices.length, bestName: best?.name ?? null, natural: best ? voiceScore(best) >= 90 : false };
}

/** true quando o navegador tem ao menos uma voz em português */
export const hasPortugueseVoice = (): boolean => getPortugueseVoices().length > 0;

/**
 * Escolhe a voz do aparelho para cada perfil, tentando usar vozes
 * DIFERENTES para perfis diferentes. A lista já vem da melhor para a pior.
 */
function pickVoice(voiceId: VoiceId): SpeechSynthesisVoice | null {
  const voices = getPortugueseVoices();
  if (!voices.length) return null;
  const best = voices[0];
  // Qualidade vem antes do gênero: uma voz do gênero pedido só é usada
  // se não for muito pior que a melhor do aparelho. Senão, a melhor voz
  // toca e a tela avisa que o aparelho não tem aquele tipo de voz boa.
  const good = (v: SpeechSynthesisVoice) => voiceScore(v) >= voiceScore(best) - 40;
  const of = (g: 'female' | 'male') => voices.filter((v) => gender(v) === g && good(v));
  switch (voiceId) {
    case 'feminina':
      return of('female')[0] ?? best;
    case 'masculina':
      return of('male')[0] ?? best;
    case 'suave': {
      const f = of('female');
      return f[1] ?? f[0] ?? best;
    }
    case 'narrativa':
      return best;
  }
}

/** true quando o perfil não achou uma voz boa do tipo pedido e usou outra */
export function isFallbackVoice(voiceId: VoiceId): boolean {
  if (voiceId !== 'masculina' && voiceId !== 'feminina') return false;
  const v = pickVoice(voiceId);
  return !v || gender(v) !== (voiceId === 'masculina' ? 'male' : 'female');
}

/* Pronúncia: o motor em português lê palavras em inglês "à brasileira"
   ("rubuíse"). Antes de falar, trocamos o nome da marca pela grafia que
   soa como em inglês. No Android, o mesmo dicionário será aplicado ao
   texto (ou via SSML/phoneme, se usarmos vozes na nuvem). */
const PRONUNCIATION: Array<[RegExp, string]> = [
  [/hubwise\s+books/gi, 'Râb-uáiz búks'],
  [/hubwise/gi, 'Râb-uáiz'],
];
export const toSpoken = (text: string): string => PRONUNCIATION.reduce((t, [re, say]) => t.replace(re, say), text);

/** Nome da voz do aparelho que cada perfil vai usar (para mostrar na tela). */
export function deviceVoiceFor(voiceId: VoiceId): string | null {
  return isSpeechSupported() ? (pickVoice(voiceId)?.name ?? null) : null;
}

function simulate(ms: number): PreviewHandle {
  let timer = 0;
  let finish: (m: PreviewMode) => void = () => {};
  const done = new Promise<PreviewMode>((resolve) => {
    finish = resolve;
    timer = window.setTimeout(() => resolve('simulated'), ms);
  });
  return {
    voiceName: null,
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
    const utter = new SpeechSynthesisUtterance(toSpoken(text));
    utter.lang = 'pt-BR';
    const voice = pickVoice(voiceId);
    if (voice) {
      utter.voice = voice;
      utter.lang = voice.lang;
    }
    utter.rate = Math.min(2, Math.max(0.5, profile.rate * speed));
    utter.pitch = 1; // nunca distorcer o tom: é o que deixava a voz "robótica"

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
    utter.onerror = (e) => {
      window.clearTimeout(watchdog);
      if (fallback || e.error === 'interrupted' || e.error === 'canceled') {
        if (!fallback) resolveDone('voice');
        return;
      }
      // Sem motor de voz (comum em Android sem TTS instalado):
      // a animação roda pelo tempo equivalente, como prometido acima.
      fallback = simulate(estimatedMs);
      fallback.done.then(resolveDone);
    };
    synth.speak(utter);

    return {
      voiceName: voice?.name ?? null,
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
