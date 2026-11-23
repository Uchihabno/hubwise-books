/* =============================================================
   Guia de componentes — "vitrine" viva do Incremento 1.
   Cada componente reutilizável aparece aqui funcionando, para
   validar visual e comportamento antes de montar as telas reais.
   (No Android, o equivalente são os @Preview do Compose.)
   ============================================================= */

import { useEffect, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import { BookOpen, Heart, LibraryBig, Plus, SearchX, Trash2, Upload } from 'lucide-react';
import { Button, Chip, IconButton, SegmentedControl, Toggle } from '../components/controls';
import { ProgressBar, ProgressSlider, SpeedStepper } from '../components/progress';
import { BottomSheet, ConfirmDialog, useToast } from '../components/overlays';
import { EmptyState, SectionHeader, TopBar } from '../components/layout';
import { Cover } from '../components/Cover';
import { MiniPlayer } from '../components/MiniPlayer';
import { VoiceCard } from '../components/VoiceCard';
import { VOICES } from '../data/voices';
import { DEMO_BOOKS } from '../data/demoBooks';
import { CATEGORIES } from '../types';
import type { Category, Speed, VoiceId } from '../types';
import { useNav } from '../navigation/NavProvider';
import { useStore } from '../state/store';
import { useVoicePreview } from '../hooks/useVoicePreview';
import { isFallbackVoice } from '../services/speech';
import './ComponentsGuide.css';

function Block({ title, note, children }: { title: string; note?: string; children: ReactNode }) {
  return (
    <section className="guide-block">
      <SectionHeader title={title} />
      {note && <p className="t-caption c-2 guide-note">{note}</p>}
      {children}
    </section>
  );
}

const SWATCHES = [
  ['Fundo', '--bg'],
  ['Superfície', '--surface'],
  ['Superfície 2', '--surface-2'],
  ['Primária', '--primary'],
  ['Destaque', '--accent'],
  ['Azul HubWise', '--blue'],
  ['Sucesso', '--success'],
  ['Erro', '--error'],
];

export function ComponentsGuide() {
  const { back } = useNav();
  const { state, dispatch } = useStore();
  const toast = useToast();
  const preview = useVoicePreview();

  const [category, setCategory] = useState<Category | 'Todas'>('Todas');
  const [view, setView] = useState<'grid' | 'list'>('grid');
  const [pause, setPause] = useState(true);
  const [pos, setPos] = useState(150);
  const [speed, setSpeed] = useState<Speed>(1.25);
  const [voice, setVoice] = useState<VoiceId>('narrativa');
  const [miniPlaying, setMiniPlaying] = useState(false);
  const [sheet, setSheet] = useState(false);
  const [dialog, setDialog] = useState(false);
  const [loading, setLoading] = useState(false);
  const loadingTimer = useRef<number | undefined>(undefined);
  // Saiu do guia antes de terminar? Cancela o "carregando" para o aviso não aparecer em outra tela.
  useEffect(() => () => window.clearTimeout(loadingTimer.current), []);

  // A vitrine usa o 1º livro da biblioteca; se ela estiver vazia, um livro de exemplo.
  const demo = state.books[0] ?? DEMO_BOOKS[0];

  return (
    <div className="screen-scroll enter-push">
      <TopBar title="Guia de componentes" onBack={back} />
      <div className="screen-pad guide">
        <p className="t-body c-2 guide-intro">
          Peças reutilizáveis do Incremento 1, funcionando. As telas dos próximos incrementos serão montadas com elas.
        </p>

        <Block title="Cores e tipografia">
          <div className="swatches">
            {SWATCHES.map(([name, token]) => (
              <div key={token} className="swatch">
                <span className="swatch__chip" style={{ background: `var(${token})` }} />
                <span className="t-caption">{name}</span>
              </div>
            ))}
          </div>
          <div className="type-specimen">
            <span className="t-display">Display 28</span>
            <span className="t-title">Título 22</span>
            <span className="t-headline">Headline 18</span>
            <span className="t-body">Corpo 15 — Montserrat, legível em telas pequenas.</span>
            <span className="t-label">Rótulo 13</span>
            <span className="t-caption c-2">Legenda 12</span>
          </div>
        </Block>

        <Block title="Botões">
          <div className="guide-col">
            <Button
              size="lg"
              icon={Upload}
              block
              loading={loading}
              onClick={() => {
                setLoading(true);
                loadingTimer.current = window.setTimeout(() => {
                  setLoading(false);
                  toast('Ação concluída', 'success');
                }, 1200);
              }}
            >
              Adicionar livro
            </Button>
            <div className="guide-row">
              <Button variant="secondary" onClick={() => toast('Botão secundário tocado')}>
                Secundário
              </Button>
              <Button variant="tonal" icon={Plus} onClick={() => toast('Botão tonal tocado')}>
                Tonal
              </Button>
              <Button variant="ghost" onClick={() => toast('Botão de texto tocado')}>
                Texto
              </Button>
            </div>
            <div className="guide-row">
              <Button size="sm" onClick={() => toast('Botão pequeno tocado')}>
                Pequeno
              </Button>
              <Button size="sm" disabled>
                Desativado
              </Button>
              <IconButton icon={Heart} label="Favoritar" variant="tonal" onClick={() => toast('Ícone tocado')} />
              <IconButton icon={Plus} label="Adicionar" variant="filled" onClick={() => toast('Ícone tocado')} />
            </div>
          </div>
        </Block>

        <Block title="Chips e seletores">
          <div className="chip-row">
            {(['Todas', ...CATEGORIES] as const).map((c) => (
              <Chip key={c} selected={category === c} onClick={() => setCategory(c)}>
                {c}
              </Chip>
            ))}
          </div>
          <SegmentedControl
            ariaLabel="Modo de visualização"
            value={view}
            onChange={setView}
            options={[
              { value: 'grid', label: 'Grade' },
              { value: 'list', label: 'Lista' },
            ]}
          />
          <Toggle
            label="Pausa entre capítulos"
            description="Dois segundos de silêncio ao virar o capítulo."
            checked={pause}
            onChange={setPause}
          />
        </Block>

        <Block title="Progresso" note="Arraste a barra, toque em qualquer ponto ou use as setas do teclado.">
          <ProgressBar value={0.42} label="Progresso do livro" />
          <ProgressSlider value={pos} max={565} onSeek={setPos} label="Posição no capítulo" />
        </Block>

        <Block
          title="Velocidade e prévia de voz"
          note={
            preview.supported
              ? 'Demonstração com a voz do navegador. Nenhum arquivo de áudio é gerado.'
              : 'Seu navegador não oferece voz: a prévia é só visual.'
          }
        >
          <SpeedStepper value={speed} onChange={setSpeed} />
          <div className="guide-col" role="radiogroup" aria-label="Voz">
            {VOICES.map((v) => (
              <VoiceCard
                key={v.id}
                voice={v}
                selected={voice === v.id}
                previewing={preview.playingId === v.id}
                onSelect={() => setVoice(v.id)}
                onPreview={() => preview.toggle(v.id, speed)}
              />
            ))}
          </div>
          {preview.lastMode === 'simulated' && (
            <p className="t-caption c-2">Última prévia foi simulada (sem som disponível).</p>
          )}
          {preview.lastMode !== 'simulated' && preview.lastVoiceName && (
            <p className="t-caption c-2">Voz do aparelho usada: {preview.lastVoiceName}</p>
          )}
          {preview.lastVoiceId && isFallbackVoice(preview.lastVoiceId) && (
            <p className="t-caption c-2">
              Este aparelho não tem uma voz {preview.lastVoiceId === 'masculina' ? 'masculina' : 'feminina'} de boa
              qualidade em português, então tocamos a melhor voz disponível.
            </p>
          )}
        </Block>

        <Block title="Capas" note="Geradas por código. Toque no coração: o favorito fica salvo.">
          {state.books.length === 0 && <p className="t-caption c-2">A biblioteca está vazia.</p>}
          <div className="covers-row">
            {state.books.map((b) => (
              <div key={b.id} className="cover-demo">
                <Cover title={b.title} author={b.author} art={b.cover} width={104} />
                <button
                  type="button"
                  className={`fav ${b.favorite ? 'is-on' : ''}`}
                  aria-pressed={b.favorite}
                  aria-label={b.favorite ? `Remover ${b.title} dos favoritos` : `Favoritar ${b.title}`}
                  onClick={() => dispatch({ type: 'book/toggleFavorite', bookId: b.id })}
                >
                  <Heart size={16} fill={b.favorite ? 'currentColor' : 'none'} />
                </button>
              </div>
            ))}
          </div>
        </Block>

        <Block title="Mini-player">
          <MiniPlayer
            title={demo.title}
            author={demo.author}
            chapter={demo.chapters[demo.position.chapterIndex]?.title ?? ''}
            art={demo.cover}
            progress={0.38}
            playing={miniPlaying}
            onTogglePlay={() => setMiniPlaying((p) => !p)}
            onOpen={() => toast('O player completo chega no Incremento 4')}
          />
        </Block>

        <Block title="Sheets, diálogos e avisos">
          <div className="guide-row">
            <Button variant="secondary" icon={BookOpen} onClick={() => setSheet(true)}>
              Sheet
            </Button>
            <Button variant="secondary" icon={Trash2} onClick={() => setDialog(true)}>
              Diálogo
            </Button>
            <Button variant="secondary" onClick={() => toast('Erro simulado: arquivo inválido', 'error')}>
              Aviso
            </Button>
          </div>
        </Block>

        <Block title="Estado vazio">
          <div className="empty-demo">
            <EmptyState
              icon={SearchX}
              title="Nenhum livro encontrado"
              description="Tente outro título ou limpe os filtros."
              action={
                <Button variant="tonal" size="sm" icon={LibraryBig} onClick={() => toast('Filtros limpos')}>
                  Limpar filtros
                </Button>
              }
            />
          </div>
        </Block>
      </div>

      <BottomSheet
        open={sheet}
        onClose={() => setSheet(false)}
        title="Velocidade de reprodução"
        description="Exemplo de sheet: arraste a alça para baixo ou toque fora para fechar."
        footer={
          <Button
            block
            onClick={() => {
              setSheet(false);
              toast(`Velocidade ${speed}x aplicada`, 'success');
            }}
          >
            Aplicar
          </Button>
        }
      >
        <SpeedStepper value={speed} onChange={setSpeed} />
      </BottomSheet>

      <ConfirmDialog
        open={dialog}
        title="Remover da biblioteca?"
        message="“Dom Casmurro” e o progresso salvo serão removidos. (Exemplo: nada é apagado aqui.)"
        confirmLabel="Remover"
        tone="danger"
        onCancel={() => setDialog(false)}
        onConfirm={() => {
          setDialog(false);
          toast('Exemplo: livro removido', 'success');
        }}
      />
    </div>
  );
}
