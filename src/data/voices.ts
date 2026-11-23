/* =============================================================
   Catálogo de vozes do HubWise Books.

   Escolhidas pelo Bruno em 23/11/2026, ouvindo amostras de vozes
   neurais abertas que rodam NO APARELHO (sem internet e sem custo
   por caractere):
   - Santa → motor Kokoro (licença Apache 2.0)
   - Faber e Cadu → motor Piper (dados de treino CC0)

   No protótipo, a prévia toca uma amostra gravada com o próprio
   motor (src/assets/voices/*.mp3, gerada por scripts/gerar-amostras-voz.py).
   No app Android, o mesmo modelo roda offline via sherpa-onnx — então
   o som do protótipo é o som do app.
   ============================================================= */

import type { VoiceId } from '../types';
import santaMp3 from '../assets/voices/santa.mp3';
import faberMp3 from '../assets/voices/faber.mp3';
import caduMp3 from '../assets/voices/cadu.mp3';

export type VoiceEngine = 'Kokoro' | 'Piper';

export interface VoiceOption {
  id: VoiceId;
  name: string;
  description: string;
  engine: VoiceEngine;
  /** frase da prévia, como aparece na tela */
  sample: string;
  /** amostra gravada com o motor da voz */
  sampleUrl: string;
}

export const VOICES: VoiceOption[] = [
  {
    id: 'santa',
    name: 'Santa',
    description: 'Narrador expressivo, para romances e contos.',
    engine: 'Kokoro',
    sample: 'Olá! Eu sou o Santa, uma das vozes do HubWise Books. Era uma vez um livro que ganhou voz.',
    sampleUrl: santaMp3,
  },
  {
    id: 'faber',
    name: 'Faber',
    description: 'Leitura clara e firme, boa para não ficção.',
    engine: 'Piper',
    sample: 'Olá! Eu sou o Faber. Comigo, seus livros ganham uma leitura clara e firme, no seu ritmo.',
    sampleUrl: faberMp3,
  },
  {
    id: 'cadu',
    name: 'Cadu',
    description: 'Tom próximo e tranquilo, para o dia a dia.',
    engine: 'Piper',
    sample: 'Olá! Eu sou o Cadu. Escolha um livro e deixe que eu conto a história pra você.',
    sampleUrl: caduMp3,
  },
];

export const voiceById = (id: VoiceId): VoiceOption => VOICES.find((v) => v.id === id) ?? VOICES[0];
