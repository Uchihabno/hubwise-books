/* =============================================================
   Início (Incremento 2).
   Ordem pensada para quem abre o app para OUVIR:
   1. Continue ouvindo (o próximo passo mais provável)
   2. Transformar um livro novo em audiobook
   3. Minha biblioteca (atalho visual)
   4. Descubra (obras em domínio público para adicionar)
   ============================================================= */

import { useState } from 'react';
import { BookPlus, Headphones, LibraryBig, Plus, Sparkles } from 'lucide-react';
import { Button } from '../components/controls';
import { EmptyState, SectionHeader } from '../components/layout';
import { Cover } from '../components/Cover';
import { ProgressBar } from '../components/progress';
import { BottomSheet, useToast } from '../components/overlays';
import { useStore } from '../state/store';
import { useNav } from '../navigation/NavProvider';
import { continueListening, progressOf, remainingSec, statusLabel } from '../state/selectors';
import { formatDuration } from '../services/format';
import { DISCOVER, discoverToBook } from '../data/discover';
import type { DiscoverItem } from '../data/discover';
import { useListen } from '../features/useBookActions';
import './Home.css';

export function Home() {
  const { state, dispatch } = useStore();
  const { push, setTab } = useNav();
  const toast = useToast();
  const actions = useListen();
  const [discoverOpen, setDiscoverOpen] = useState<DiscoverItem | null>(null);

  const current = continueListening(state.books)[0];
  const shelf = state.books.slice(0, 8);
  const discover = DISCOVER.filter((d) => !state.books.some((b) => b.id === d.id));

  const addDiscover = (item: DiscoverItem) => {
    dispatch({ type: 'book/add', book: discoverToBook(item, new Date().toISOString()) });
    setDiscoverOpen(null);
    toast(`“${item.title}” está na sua biblioteca`, 'success');
  };

  return (
    <div className="screen-scroll enter-fade">
      <div className="screen-pad home">
        <header className="home__hello">
          <h1 className="t-title">Olá, Bruno!</h1>
          <p className="t-body c-2">Seus livros, no seu ritmo.</p>
        </header>

        {/* 1. Continue ouvindo */}
        <SectionHeader title="Continue ouvindo" />
        {current ? (
          <article className="resume">
            <button
              type="button"
              className="resume__open"
              onClick={() => push({ name: 'details', bookId: current.id })}
              aria-label={`Ver detalhes de ${current.title}`}
            >
              <Cover title={current.title} author={current.author} art={current.cover} width={84} showText={false} />
              <span className="resume__text">
                <span className="t-headline resume__title">{current.title}</span>
                <span className="t-caption c-2">{current.author}</span>
                <span className="t-label resume__chapter">{current.chapters[current.position.chapterIndex]?.title}</span>
              </span>
            </button>
            <ProgressBar value={progressOf(current)} label={`Progresso de ${current.title}`} />
            <div className="resume__foot">
              <span className="t-caption c-2">
                {Math.round(progressOf(current) * 100)}% · faltam {formatDuration(remainingSec(current) / current.speed)}
              </span>
              <Button size="sm" icon={Headphones} onClick={() => actions.listen(current.id)}>
                Continuar
              </Button>
            </div>
          </article>
        ) : (
          <div className="resume resume--empty">
            <EmptyState
              icon={Headphones}
              title="Nada em andamento"
              description="Quando você começar um livro, ele aparece aqui para continuar de onde parou."
              action={
                <Button variant="tonal" size="sm" icon={LibraryBig} onClick={() => setTab('library')}>
                  Abrir biblioteca
                </Button>
              }
            />
          </div>
        )}

        {/* 2. Converter um livro novo */}
        <section className="convert" aria-labelledby="convert-title">
          <span className="convert__icon" aria-hidden="true">
            <Sparkles size={22} />
          </span>
          <div className="convert__text">
            <h2 id="convert-title" className="t-headline">
              Transforme seu livro em audiobook
            </h2>
            <p className="t-caption c-2">PDF, EPUB ou TXT, narrado com a voz que você escolher.</p>
          </div>
          <Button
            variant="primary"
            icon={BookPlus}
            block
            onClick={() => toast('A importação de livros chega no Incremento 3')}
          >
            Importar livro
          </Button>
        </section>

        {/* 3. Minha biblioteca */}
        <SectionHeader title="Minha biblioteca" actionLabel="Ver tudo" onAction={() => setTab('library')} />
        {shelf.length ? (
          <ul className="shelf" aria-label="Livros da biblioteca">
            {shelf.map((b) => (
              <li key={b.id}>
                <button type="button" className="shelf__item" onClick={() => push({ name: 'details', bookId: b.id })}>
                  <Cover title={b.title} author={b.author} art={b.cover} width={108} />
                  <span className="t-label shelf__title">{b.title}</span>
                  <span className="t-caption c-2">{statusLabel(b)}</span>
                </button>
              </li>
            ))}
          </ul>
        ) : (
          <p className="t-body c-2">Sua biblioteca está vazia. Adicione uma obra do Descubra abaixo.</p>
        )}

        {/* 4. Descubra */}
        <SectionHeader title="Descubra" />
        <p className="t-caption c-2 home__note">Clássicos em domínio público, livres para ouvir.</p>
        {discover.length ? (
          <ul className="discover" aria-label="Obras para descobrir">
            {discover.map((d) => (
              <li key={d.id}>
                <button type="button" className="discover__item" onClick={() => setDiscoverOpen(d)}>
                  <Cover title={d.title} author={d.author} art={d.cover} width={64} showText={false} />
                  <span className="discover__text">
                    <span className="t-label">{d.title}</span>
                    <span className="t-caption c-2">
                      {d.author} · {d.year}
                    </span>
                  </span>
                  <Plus size={20} className="discover__plus" aria-hidden="true" />
                </button>
              </li>
            ))}
          </ul>
        ) : (
          <p className="t-body c-2">Você já adicionou todas as sugestões. Novas obras chegam em breve.</p>
        )}
      </div>

      <BottomSheet
        open={Boolean(discoverOpen)}
        onClose={() => setDiscoverOpen(null)}
        title={discoverOpen?.title ?? ''}
        description={discoverOpen ? `${discoverOpen.author} · ${discoverOpen.year} · ${discoverOpen.pages} páginas` : undefined}
        footer={
          discoverOpen && (
            <Button block icon={Plus} onClick={() => addDiscover(discoverOpen)}>
              Adicionar à biblioteca
            </Button>
          )
        }
      >
        {discoverOpen && (
          <div className="discover-sheet">
            <Cover title={discoverOpen.title} author={discoverOpen.author} art={discoverOpen.cover} width={96} />
            <div>
              <p className="t-body">{discoverOpen.blurb}</p>
              <p className="t-caption c-2">Entra como “Aguardando narração”: você escolhe a voz antes de ouvir.</p>
            </div>
          </div>
        )}
      </BottomSheet>
      {actions.element}
    </div>
  );
}
