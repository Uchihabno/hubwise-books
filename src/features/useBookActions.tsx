/* =============================================================
   Ações sobre um livro, compartilhadas por Biblioteca e Detalhes:
   ouvir, ver detalhes, favoritar, editar e remover.

   Por que um "hook" que devolve os sheets/diálogos já prontos?
   Assim cada tela só chama `actions.openMenu(id)` e coloca
   `{actions.element}` no fim do JSX — o comportamento é idêntico
   nas duas telas e só existe num lugar.
   No Android: um ViewModel compartilhado + ModalBottomSheet.
   ============================================================= */

import { useId, useRef, useState } from 'react';
import { BookOpenText, Headphones, Heart, HeartOff, Pencil, Trash2, Wand2 } from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import { BottomSheet, ConfirmDialog, useToast } from '../components/overlays';
import { Button, Chip, TextField } from '../components/controls';
import { useStore } from '../state/store';
import { useNav } from '../navigation/NavProvider';
import { CATEGORIES } from '../types';
import type { Book, Category } from '../types';
import './bookActions.css';

interface Options {
  /** chamado depois de remover (ex.: Detalhes volta para a tela anterior) */
  onRemoved?: () => void;
  /** esconde "Ver detalhes" quando já estamos nos Detalhes */
  inDetails?: boolean;
}

/**
 * Só a ação "ouvir" (Início usa apenas isto).
 * Revisão do Inc. 2 (achado 1): tocar num capítulo diferente do atual,
 * num livro já começado, pede confirmação — o progresso salvo muda.
 */
export function useListen() {
  const { state, dispatch } = useStore();
  const { setTab, push } = useNav();
  const [pending, setPending] = useState<{ bookId: string; chapterIndex: number } | null>(null);
  const lastPending = useRef(pending);
  if (pending) lastPending.current = pending;

  const go = (bookId: string, chapterIndex?: number) => {
    dispatch({ type: 'player/load', bookId, at: new Date().toISOString(), chapterIndex });
    setTab('player');
  };

  /** Ouvir: carrega no player e vai para a aba Player */
  const listen = (bookId: string, chapterIndex?: number) => {
    const book = state.books.find((b) => b.id === bookId);
    if (!book) return;
    if (book.status === 'needs-narration') {
      // Sem narração: abre a tela de Narração (Incremento 3)
      push({ name: 'narration', bookId });
      return;
    }
    if (chapterIndex === undefined) return go(bookId);
    const started = book.completed || book.position.chapterIndex > 0 || book.position.sec > 0;
    if (!book.completed && chapterIndex === book.position.chapterIndex) return go(bookId); // retoma de onde parou
    if (!started) return go(bookId, chapterIndex);
    setPending({ bookId, chapterIndex });
  };

  const shown = pending ?? lastPending.current;
  const shownBook = state.books.find((b) => b.id === shown?.bookId);
  const element = (
    <ConfirmDialog
      open={Boolean(pending)}
      title="Ouvir a partir deste capítulo?"
      message={
        shownBook && shown
          ? `“${shownBook.title}” passa a continuar do início de “${shownBook.chapters[shown.chapterIndex]?.title}”. O ponto onde você parou será substituído.`
          : ''
      }
      confirmLabel="Ouvir daqui"
      onCancel={() => setPending(null)}
      onConfirm={() => {
        if (pending) go(pending.bookId, pending.chapterIndex);
        setPending(null);
      }}
    />
  );
  return { listen, element };
}

export function useBookActions({ onRemoved, inDetails }: Options = {}) {
  const { state, dispatch } = useStore();
  const { push } = useNav();
  const toast = useToast();
  const listener = useListen();
  const listen = listener.listen;
  const formId = useId();

  const [menuId, setMenuId] = useState<string | null>(null);
  const [editId, setEditId] = useState<string | null>(null);
  const [removeId, setRemoveId] = useState<string | null>(null);
  const [form, setForm] = useState({ title: '', author: '', category: 'Literatura' as Category });
  const [tried, setTried] = useState(false);

  const find = (id: string | null): Book | undefined => state.books.find((b) => b.id === id);
  // Revisão (achado 4): durante a animação de saída o id já é null;
  // guardamos o último livro mostrado para o conteúdo não sumir antes da hora.
  const lastMenu = useRef<Book | undefined>(undefined);
  const lastRemove = useRef<Book | undefined>(undefined);
  const menuBook = find(menuId);
  const editBook = find(editId);
  const removeBook = find(removeId);
  if (menuBook) lastMenu.current = menuBook;
  if (removeBook) lastRemove.current = removeBook;
  const shownMenu = menuBook ?? lastMenu.current;
  const shownRemove = removeBook ?? lastRemove.current;

  const openEdit = (bookId: string) => {
    const b = find(bookId);
    if (!b) return;
    setForm({ title: b.title, author: b.author, category: b.category });
    setTried(false);
    setEditId(bookId);
  };

  const toggleFavorite = (bookId: string) => {
    const b = find(bookId);
    if (!b) return;
    dispatch({ type: 'book/toggleFavorite', bookId });
    toast(b.favorite ? 'Removido dos favoritos' : 'Adicionado aos favoritos', 'success');
  };

  // Fecha o menu e já abre o próximo passo (revisão, achado 5: sem
  // intervalo em que o "voltar" fecharia a tela em vez do overlay)
  const fromMenu = (fn: () => void) => () => {
    setMenuId(null);
    fn();
  };

  const titleError = tried && !form.title.trim() ? 'Informe o título' : undefined;
  const authorError = tried && !form.author.trim() ? 'Informe o autor' : undefined;

  const saveEdit = () => {
    setTried(true);
    if (!editBook || !form.title.trim() || !form.author.trim()) return;
    dispatch({
      type: 'book/update',
      bookId: editBook.id,
      patch: { title: form.title.trim(), author: form.author.trim(), category: form.category },
    });
    setEditId(null);
    toast('Informações salvas', 'success');
  };

  const confirmRemove = () => {
    if (!removeBook) return;
    dispatch({ type: 'book/remove', bookId: removeBook.id });
    setRemoveId(null);
    toast(`“${removeBook.title}” foi removido`, 'success');
    onRemoved?.();
  };

  const element = (
    <>
      <BottomSheet open={Boolean(menuBook)} onClose={() => setMenuId(null)} title={shownMenu?.title ?? ''} description={shownMenu?.author}>
        {shownMenu && (
          <div className="action-list">
            {shownMenu.status === 'ready' ? (
              <ActionRow icon={Headphones} label={shownMenu.completed ? 'Ouvir de novo' : 'Ouvir'} onClick={fromMenu(() => listen(shownMenu.id))} />
            ) : (
              <ActionRow icon={Wand2} label="Configurar narração" onClick={fromMenu(() => listen(shownMenu.id))} />
            )}
            {!inDetails && (
              <ActionRow
                icon={BookOpenText}
                label="Ver detalhes"
                onClick={fromMenu(() => push({ name: 'details', bookId: shownMenu.id }))}
              />
            )}
            <ActionRow
              icon={shownMenu.favorite ? HeartOff : Heart}
              label={shownMenu.favorite ? 'Remover dos favoritos' : 'Adicionar aos favoritos'}
              onClick={fromMenu(() => toggleFavorite(shownMenu.id))}
            />
            <ActionRow icon={Pencil} label="Editar informações" onClick={fromMenu(() => openEdit(shownMenu.id))} />
            <ActionRow icon={Trash2} label="Remover da biblioteca" danger onClick={fromMenu(() => setRemoveId(shownMenu.id))} />
          </div>
        )}
      </BottomSheet>

      <BottomSheet
        open={Boolean(editBook)}
        onClose={() => setEditId(null)}
        title="Editar informações"
        footer={
          <Button block type="submit" form={formId}>
            Salvar
          </Button>
        }
      >
        {/* <form>: Enter no teclado também salva (revisão, achado 10) */}
        <form
          id={formId}
          className="edit-form"
          onSubmit={(e) => {
            e.preventDefault();
            saveEdit();
          }}
        >
          <TextField label="Título" value={form.title} onChange={(title) => setForm((f) => ({ ...f, title }))} error={titleError} />
          <TextField label="Autor" value={form.author} onChange={(author) => setForm((f) => ({ ...f, author }))} error={authorError} />
          <fieldset className="edit-form__group">
            <legend className="t-label field__label">Categoria</legend>
            <div className="edit-form__chips">
              {CATEGORIES.map((c) => (
                <Chip key={c} selected={form.category === c} onClick={() => setForm((f) => ({ ...f, category: c }))}>
                  {c}
                </Chip>
              ))}
            </div>
          </fieldset>
        </form>
      </BottomSheet>

      <ConfirmDialog
        open={Boolean(removeBook)}
        title="Remover da biblioteca?"
        message={
          shownRemove
            ? `“${shownRemove.title}” e o progresso salvo serão removidos deste aparelho. Essa ação não pode ser desfeita.`
            : ''
        }
        confirmLabel="Remover"
        tone="danger"
        onCancel={() => setRemoveId(null)}
        onConfirm={confirmRemove}
      />
      {listener.element}
    </>
  );

  return { openMenu: setMenuId, openEdit, askRemove: setRemoveId, listen, toggleFavorite, element };
}

function ActionRow({ icon: Icon, label, onClick, danger }: { icon: LucideIcon; label: string; onClick: () => void; danger?: boolean }) {
  return (
    <button type="button" className={`action-row ${danger ? 'is-danger' : ''}`} onClick={onClick}>
      <Icon size={20} aria-hidden="true" />
      <span className="t-body">{label}</span>
    </button>
  );
}
