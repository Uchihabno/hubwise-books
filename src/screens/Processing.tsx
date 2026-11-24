/* =============================================================
   Processamento (Incremento 3).
   4 etapas com check animado e barra contínua. Ao terminar, o
   livro entra na biblioteca como "Aguardando narração" e aparece
   o resumo (capítulos, páginas, duração estimada).
   - Arquivos com erro param na etapa em que o problema aparece.
   - "Cancelar" e o voltar pedem confirmação enquanto roda.
   - A conversão é SIMULADA nesta demonstração (dito no rodapé).
   No Android: um Worker (WorkManager) lê o arquivo e divide os
   capítulos; esta tela observa o progresso dele.
   ============================================================= */

import { useEffect, useRef, useState } from 'react';
import type { RefObject } from 'react';
import { Check, CircleAlert, FileSearch, Loader, Wand2 } from 'lucide-react';
import { Button } from '../components/controls';
import { EmptyState, TopBar } from '../components/layout';
import { ProgressBar } from '../components/progress';
import { ConfirmDialog, useToast } from '../components/overlays';
import { Cover } from '../components/Cover';
import { useStore } from '../state/store';
import { useNav } from '../navigation/NavProvider';
import { ERROR_COPY, PROCESS_STEPS, fileToBook, importFileById } from '../data/importCatalog';
import { totalSec } from '../state/selectors';
import { formatDuration } from '../services/format';
import { prefersReducedMotion } from '../features/motion';
import type { Book } from '../types';
import './flow.css';

type Phase = 'running' | 'error' | 'done';

export function Processing({ fileId }: { fileId: string }) {
  const { state, dispatch } = useStore();
  const { pop, replace, registerOverlay } = useNav();
  const toast = useToast();
  const file = importFileById(fileId);

  // step = etapa atual (0 a 3); 4 = todas concluídas
  const [step, setStep] = useState(0);
  const [phase, setPhase] = useState<Phase>('running');
  const [confirmCancel, setConfirmCancel] = useState(false);
  const [book, setBook] = useState<Book | null>(null);
  const timer = useRef<number | undefined>(undefined);
  // Revisão do Inc. 3: quando "Cancelar" some (erro ou fim), o foco vai para o novo conteúdo
  const errorRef = useRef<HTMLDivElement>(null);
  const summaryTitleRef = useRef<HTMLHeadingElement>(null);
  useEffect(() => {
    const target: RefObject<HTMLElement | null> = phase === 'error' ? errorRef : summaryTitleRef;
    if (phase !== 'running') window.setTimeout(() => target.current?.focus(), 0);
  }, [phase]);

  // Avança uma etapa por vez. Para na etapa do erro, se houver.
  useEffect(() => {
    if (!file || phase !== 'running' || confirmCancel) return;
    const stepMs = prefersReducedMotion() ? 250 : 900;
    timer.current = window.setTimeout(() => {
      if (file.error && step === file.error.atStep) {
        setPhase('error');
        return;
      }
      if (step < PROCESS_STEPS.length - 1) {
        setStep(step + 1);
        return;
      }
      // Última etapa: o livro entra na biblioteca
      const created = fileToBook(file, new Date().toISOString(), state.prefs.defaultVoice, state.prefs.defaultSpeed);
      if (created) {
        dispatch({ type: 'book/add', book: created });
        setBook(created);
      }
      setStep(PROCESS_STEPS.length);
      setPhase('done');
    }, stepMs);
    return () => window.clearTimeout(timer.current);
  }, [file, phase, step, confirmCancel, dispatch, state.prefs.defaultVoice, state.prefs.defaultSpeed]);

  // Enquanto processa, o "voltar" pergunta antes de cancelar
  useEffect(() => {
    if (phase !== 'running') return;
    return registerOverlay(() => setConfirmCancel(true));
  }, [phase, registerOverlay]);

  if (!file) {
    return (
      <div className="screen-scroll enter-push">
        <TopBar onBack={pop} title="Processando" />
        <EmptyState icon={FileSearch} title="Arquivo não encontrado" description="Volte e selecione o arquivo de novo." />
      </div>
    );
  }

  const progress = phase === 'done' ? 1 : (step + (phase === 'error' ? 0 : 0.5)) / PROCESS_STEPS.length;
  const err = phase === 'error' && file.error ? ERROR_COPY[file.error.kind] : null;

  return (
    <div className="screen-scroll enter-push">
      <TopBar
        onBack={() => (phase === 'running' ? setConfirmCancel(true) : pop())}
        title={phase === 'done' ? 'Livro importado' : 'Processando'}
      />
      <div className="screen-pad flow">
        {phase !== 'done' && (
          <>
            <p className="t-label processing__file">{file.fileName}</p>
            <ProgressBar value={progress} label="Progresso do processamento" />
            <ol className="steps" aria-live={phase === 'running' ? 'polite' : 'off'}>
              {PROCESS_STEPS.map((label, i) => {
                const st = i < step ? 'done' : i === step ? (phase === 'error' ? 'error' : 'active') : 'todo';
                return (
                  <li key={label} className={`step is-${st}`}>
                    <span className="step__mark" aria-hidden="true">
                      {st === 'done' ? (
                        <Check size={16} />
                      ) : st === 'error' ? (
                        <CircleAlert size={16} />
                      ) : st === 'active' ? (
                        <Loader size={16} className="spin" />
                      ) : (
                        i + 1
                      )}
                    </span>
                    <span className="t-body">{label}</span>
                    <span className="sr-only">
                      {st === 'done' ? 'concluída' : st === 'error' ? 'com erro' : st === 'active' ? 'em andamento' : 'pendente'}
                    </span>
                  </li>
                );
              })}
            </ol>
          </>
        )}

        {phase === 'running' && (
          <Button variant="secondary" block onClick={() => setConfirmCancel(true)}>
            Cancelar
          </Button>
        )}

        {err && (
          <>
            <div className="notice is-error" role="alert" ref={errorRef} tabIndex={-1}>
              <CircleAlert size={22} aria-hidden="true" />
              <div>
                <p className="t-label">{err.title}</p>
                <p className="t-caption">{err.message}</p>
              </div>
            </div>
            <div className="flow__actions">
              <Button block onClick={() => replace({ name: 'import' })}>
                Escolher outro arquivo
              </Button>
              <Button variant="ghost" block onClick={pop}>
                Voltar
              </Button>
            </div>
          </>
        )}

        {phase === 'done' && book && (
          <section className="summary" aria-labelledby="summary-title">
            <Cover title={book.title} author={book.author} art={book.cover} width={132} />
            <h2 id="summary-title" className="t-title" ref={summaryTitleRef} tabIndex={-1}>
              {book.title}
            </h2>
            <p className="t-body c-2">{book.author}</p>
            <dl className="summary__stats">
              <div>
                <dt className="t-caption c-2">Capítulos</dt>
                <dd className="t-headline">{book.chapters.length}</dd>
              </div>
              <div>
                <dt className="t-caption c-2">Páginas</dt>
                <dd className="t-headline">{book.pages}</dd>
              </div>
              <div>
                <dt className="t-caption c-2">Duração estimada</dt>
                <dd className="t-headline">{formatDuration(totalSec(book))}</dd>
              </div>
            </dl>
            <p className="t-caption c-2">O livro já está na sua biblioteca. Falta só escolher a voz.</p>
            <div className="flow__actions">
              <Button size="lg" block icon={Wand2} onClick={() => replace({ name: 'narration', bookId: book.id })}>
                Configurar narração
              </Button>
              <Button
                variant="ghost"
                block
                onClick={() => {
                  toast('Ele fica na biblioteca como “Aguardando narração”');
                  pop();
                }}
              >
                Fazer depois
              </Button>
            </div>
          </section>
        )}

        <p className="t-caption c-2 flow__note">Demonstração: a leitura do arquivo e a conversão são simuladas.</p>
      </div>

      <ConfirmDialog
        open={confirmCancel}
        title="Cancelar a importação?"
        message="O arquivo não será adicionado à biblioteca."
        confirmLabel="Cancelar importação"
        cancelLabel="Continuar"
        tone="danger"
        onCancel={() => setConfirmCancel(false)}
        onConfirm={() => {
          setConfirmCancel(false);
          window.clearTimeout(timer.current);
          setPhase('error'); // para o processamento antes de sair
          pop();
        }}
      />
    </div>
  );
}
