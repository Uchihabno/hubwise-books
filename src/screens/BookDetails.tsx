/* =============================================================
   Detalhes do livro (Incremento 2).
   Abre por cima da Início ou da Biblioteca e mantém a barra
   inferior. Mostra capa, dados, progresso, ação principal
   (Ouvir / Continuar / Ouvir de novo / Configurar narração),
   Recomeçar com confirmação e a lista de capítulos com o que
   já foi ouvido marcado.
   ============================================================= */

import { useState } from 'react';
import { BookX, Check, EllipsisVertical, Headphones, Heart, RotateCcw, Wand2 } from 'lucide-react';
import { Button, IconButton } from '../components/controls';
import { EmptyState, TopBar } from '../components/layout';
import { Cover } from '../components/Cover';
import { ProgressBar } from '../components/progress';
import { ConfirmDialog, useToast } from '../components/overlays';
import { useStore } from '../state/store';
import { useNav } from '../navigation/NavProvider';
import { chapterState, isStarted, progressOf, remainingSec, totalSec } from '../state/selectors';
import { formatDuration, formatSpeed } from '../services/format';
import { voiceById } from '../data/voices';
import { useBookActions } from '../features/useBookActions';
import './BookDetails.css';

export function BookDetails({ bookId }: { bookId: string }) {
  const { state, dispatch } = useStore();
  const { back, pop } = useNav();
  const toast = useToast();
  const actions = useBookActions({ inDetails: true, onRemoved: pop });
  const [confirmRestart, setConfirmRestart] = useState(false);
  const book = state.books.find((b) => b.id === bookId);

  if (!book) {
    return (
      <div className="screen-scroll enter-push">
        <TopBar onBack={back} />
        <EmptyState
          icon={BookX}
          title="Livro não encontrado"
          description="Ele pode ter sido removido da biblioteca."
          action={
            <Button variant="tonal" size="sm" onClick={back}>
              Voltar
            </Button>
          }
        />
        {actions.element}
      </div>
    );
  }

  const ready = book.status === 'ready';
  const started = isStarted(book);
  const pct = Math.round(progressOf(book) * 100);
  const chapterNo = book.position.chapterIndex + 1;
  const mainLabel = !ready ? 'Configurar narração' : book.completed ? 'Ouvir de novo' : started ? 'Continuar' : 'Ouvir';

  const progressText = !ready
    ? 'Aguardando narração: escolha a voz para gerar o audiobook.'
    : book.completed
      ? 'Concluído. Você ouviu o livro inteiro.'
      : started
        ? `Capítulo ${chapterNo} de ${book.chapters.length} · ${pct}% · faltam ${formatDuration(remainingSec(book) / book.speed)} em ${formatSpeed(book.speed)}`
        : `Ainda não iniciado · ${formatDuration(totalSec(book))} no total`;

  return (
    <div className="screen-scroll enter-push">
      <TopBar
        onBack={back}
        actions={
          <>
            <IconButton
              icon={Heart}
              label="Favorito"
              active={book.favorite}
              aria-pressed={book.favorite}
              onClick={() => actions.toggleFavorite(book.id)}
            />
            <IconButton icon={EllipsisVertical} label="Mais ações" onClick={() => actions.openMenu(book.id)} />
          </>
        }
      />
      <div className="screen-pad details">
        <div className="details__hero">
          <Cover title={book.title} author={book.author} art={book.cover} width={168} />
          <h1 className="t-title details__title">{book.title}</h1>
          <p className="t-body c-2 details__author">{book.author}</p>
          <ul className="details__meta" aria-label="Informações do livro">
            <li>{book.category}</li>
            <li>{book.format}</li>
            {book.pages > 0 && <li>{book.pages} páginas</li>}
            <li>{formatDuration(totalSec(book))}</li>
          </ul>
        </div>

        <section className="details__progress" aria-label="Progresso">
          {ready && <ProgressBar value={progressOf(book)} label={`Progresso de ${book.title}`} />}
          <p className={`t-caption ${ready ? 'c-2' : 'details__waiting'}`}>{progressText}</p>
        </section>

        <div className="details__actions">
          <Button size="lg" block icon={ready ? Headphones : Wand2} onClick={() => actions.listen(book.id)}>
            {mainLabel}
          </Button>
          {ready && started && !book.completed && (
            <Button variant="secondary" icon={RotateCcw} block onClick={() => setConfirmRestart(true)}>
              Recomeçar
            </Button>
          )}
        </div>

        {ready && (
          <p className="t-caption c-2 details__voice">
            Voz {voiceById(book.voice).name} · {formatSpeed(book.speed)}
          </p>
        )}

        <h2 className="t-headline details__chapters-title">Capítulos</h2>
        <ol className="chapters">
          {book.chapters.map((c, i) => {
            const st = chapterState(book, i);
            return (
              <li key={c.id}>
                <button
                  type="button"
                  className={`chapter is-${st}`}
                  onClick={() => actions.listen(book.id, i)}
                  aria-label={`${c.title}, ${formatDuration(c.durationSec)}${st === 'done' ? ', ouvido' : st === 'current' ? ', em andamento' : ''}`}
                >
                  <span className="chapter__mark" aria-hidden="true">
                    {st === 'done' ? <Check size={16} /> : st === 'current' ? <span className="chapter__dot" /> : i + 1}
                  </span>
                  <span className="t-body chapter__title">{c.title}</span>
                  <span className="t-caption c-2">{formatDuration(c.durationSec)}</span>
                </button>
              </li>
            );
          })}
        </ol>
      </div>

      <ConfirmDialog
        open={confirmRestart}
        title="Recomeçar o livro?"
        message={`O progresso de “${book.title}” volta para o início do capítulo 1.`}
        confirmLabel="Recomeçar"
        onCancel={() => setConfirmRestart(false)}
        onConfirm={() => {
          setConfirmRestart(false);
          dispatch({ type: 'book/restart', bookId: book.id });
          toast('Progresso reiniciado', 'success');
        }}
      />
      {actions.element}
    </div>
  );
}
