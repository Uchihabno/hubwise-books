/* Card de seleção de voz com botão de prévia.
   Selecionar (toque no card) e ouvir (botão) são ações separadas. */

import { AudioLines, BookOpen, Feather, Mic, Play } from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import type { VoiceId } from '../types';
import type { VoiceOption } from '../data/voices';
import './VoiceCard.css';

const ICONS: Record<VoiceId, LucideIcon> = {
  feminina: Mic,
  masculina: AudioLines,
  suave: Feather,
  narrativa: BookOpen,
};

interface Props {
  voice: VoiceOption;
  selected: boolean;
  previewing: boolean;
  onSelect: () => void;
  onPreview: () => void;
}

export function VoiceCard({ voice, selected, previewing, onSelect, onPreview }: Props) {
  const Icon = ICONS[voice.id];
  return (
    <div className={`voicecard ${selected ? 'is-selected' : ''}`}>
      <button type="button" className="voicecard__main" role="radio" aria-checked={selected} onClick={onSelect}>
        <span className="voicecard__icon">
          <Icon size={20} />
        </span>
        <span className="voicecard__text">
          <span className="t-label">{voice.name}</span>
          <span className="t-caption c-2">{voice.description}</span>
        </span>
      </button>
      <button
        type="button"
        className={`voicecard__preview ${previewing ? 'is-playing' : ''}`}
        onClick={onPreview}
        aria-label={previewing ? `Parar prévia: ${voice.name}` : `Ouvir prévia: ${voice.name}`}
      >
        {previewing ? (
          <span className="eq" aria-hidden="true">
            <span />
            <span />
            <span />
          </span>
        ) : (
          <Play size={16} fill="currentColor" />
        )}
      </button>
    </div>
  );
}
