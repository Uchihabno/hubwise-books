/* Mini-player persistente (componente "de apresentação": recebe
   tudo por props). No Incremento 4 ele é ligado ao estado real do
   player; aqui já existe para validar visual e interação. */

import { Pause, Play } from 'lucide-react';
import type { CoverArt } from '../types';
import { Cover } from './Cover';
import { ProgressBar } from './progress';
import './MiniPlayer.css';

interface Props {
  title: string;
  author: string;
  chapter: string;
  art: CoverArt;
  /** progresso do capítulo, 0 a 1 */
  progress: number;
  playing: boolean;
  onTogglePlay: () => void;
  onOpen: () => void;
}

export function MiniPlayer({ title, author, chapter, art, progress, playing, onTogglePlay, onOpen }: Props) {
  return (
    <div className="miniplayer">
      <ProgressBar value={progress} thin label="Progresso do capítulo" />
      <div className="miniplayer__row">
        <button type="button" className="miniplayer__open" onClick={onOpen} aria-label={`Abrir player: ${title}`}>
          <Cover title={title} author={author} art={art} width={36} showText={false} />
          <span className="miniplayer__text">
            <span className="t-label miniplayer__title">{title}</span>
            <span className="t-caption c-2 miniplayer__title">{chapter}</span>
          </span>
        </button>
        <button
          type="button"
          className="miniplayer__play"
          onClick={onTogglePlay}
          aria-label={playing ? 'Pausar' : 'Reproduzir'}
        >
          {playing ? <Pause size={22} fill="currentColor" /> : <Play size={22} fill="currentColor" />}
        </button>
      </div>
    </div>
  );
}
