/* Catálogo das 4 vozes do protótipo (Tela 06 usará estes dados). */
import type { VoiceId } from '../types';

export interface VoiceOption {
  id: VoiceId;
  name: string;
  description: string;
  /** frase curta usada na prévia */
  sample: string;
}

export const VOICES: VoiceOption[] = [
  {
    id: 'feminina',
    name: 'Voz feminina natural',
    description: 'Clara e próxima, boa para o dia a dia.',
    sample: 'Olá! Esta é a voz feminina natural do HubWise Books.',
  },
  {
    id: 'masculina',
    name: 'Voz masculina natural',
    description: 'Grave e firme, ótima para não ficção.',
    sample: 'Olá! Esta é a voz masculina natural do HubWise Books.',
  },
  {
    id: 'suave',
    name: 'Voz suave',
    description: 'Ritmo calmo, ideal para ouvir antes de dormir.',
    sample: 'Respire fundo. Esta é a voz suave, para ouvir com calma.',
  },
  {
    id: 'narrativa',
    name: 'Voz narrativa',
    description: 'Expressiva, feita para romances e contos.',
    sample: 'Era uma vez um livro que ganhou voz. Esta é a voz narrativa.',
  },
];

export const voiceById = (id: VoiceId): VoiceOption => VOICES.find((v) => v.id === id) ?? VOICES[0];
