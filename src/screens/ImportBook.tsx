/* =============================================================
   Importação (Incremento 3).
   Uma ação principal: "Selecionar arquivo". O seletor é um sheet
   com 7 arquivos de demonstração (3 válidos, 4 com erro).
   - Formato não suportado é recusado aqui mesmo.
   - Livro que já está na biblioteca: avisa e oferece abrir.
   - Válido: segue para o Processamento (substitui esta tela na
     pilha, então "voltar" lá leva para onde o usuário começou).
   No Android: Intent ACTION_OPEN_DOCUMENT com os tipos PDF/EPUB/TXT.
   ============================================================= */

import { useState } from 'react';
import { BookCheck, FileText, FileUp, FileWarning, Upload } from 'lucide-react';
import { Button } from '../components/controls';
import { TopBar } from '../components/layout';
import { BottomSheet } from '../components/overlays';
import { Cover } from '../components/Cover';
import { useStore } from '../state/store';
import { useNav } from '../navigation/NavProvider';
import { ERROR_COPY, IMPORT_FILES } from '../data/importCatalog';
import type { ImportFile } from '../data/importCatalog';
import './flow.css';

type Notice = { kind: 'unsupported' | 'duplicate'; file: ImportFile } | null;

export function ImportBook() {
  const { state } = useStore();
  const { back, replace, push } = useNav();
  const [pickerOpen, setPickerOpen] = useState(false);
  const [notice, setNotice] = useState<Notice>(null);

  // Só livros que vieram do importador (não os de demonstração nem os do Descubra)
  const recent = state.books
    .filter((b) => IMPORT_FILES.some((f) => f.book?.id === b.id))
    .sort((a, b) => (Date.parse(b.importedAt) || 0) - (Date.parse(a.importedAt) || 0))
    .slice(0, 3);

  const choose = (file: ImportFile) => {
    setPickerOpen(false);
    if (file.error?.kind === 'unsupported') return setNotice({ kind: 'unsupported', file });
    if (file.book && state.books.some((b) => b.id === file.book?.id)) return setNotice({ kind: 'duplicate', file });
    setNotice(null);
    replace({ name: 'processing', fileId: file.id });
  };

  const dupBook = notice?.kind === 'duplicate' ? state.books.find((b) => b.id === notice.file.book?.id) : undefined;

  return (
    <div className="screen-scroll enter-push">
      <TopBar onBack={back} title="Importar livro" />
      <div className="screen-pad flow">
        <section className="dropzone" aria-labelledby="import-title">
          <span className="dropzone__icon" aria-hidden="true">
            <FileUp size={34} />
          </span>
          <h2 id="import-title" className="t-headline">
            Escolha um livro para ouvir
          </h2>
          <p className="t-body c-2">Toque para selecionar um arquivo PDF, EPUB ou TXT do seu celular.</p>
          <Button size="lg" icon={Upload} onClick={() => setPickerOpen(true)}>
            Selecionar arquivo
          </Button>
        </section>

        {notice?.kind === 'unsupported' && (
          <div className="notice is-error" role="alert">
            <FileWarning size={22} aria-hidden="true" />
            <div>
              <p className="t-label">{ERROR_COPY.unsupported.title}</p>
              <p className="t-caption">
                “{notice.file.fileName}”. {ERROR_COPY.unsupported.message}
              </p>
            </div>
          </div>
        )}
        {notice?.kind === 'duplicate' && dupBook && (
          <div className="notice" role="status">
            <BookCheck size={22} aria-hidden="true" />
            <div>
              <p className="t-label">Este livro já está na sua biblioteca</p>
              <p className="t-caption">“{dupBook.title}” foi importado antes. Você pode abrir o livro que já existe.</p>
              <Button size="sm" variant="tonal" onClick={() => replace({ name: 'details', bookId: dupBook.id })}>
                Abrir livro
              </Button>
            </div>
          </div>
        )}

        {recent.length > 0 && (
          <>
            <h2 className="t-label c-2 flow__subtitle">Importados recentemente</h2>
            <ul className="recent">
              {recent.map((b) => (
                <li key={b.id}>
                  <button type="button" className="recent__item" onClick={() => push({ name: 'details', bookId: b.id })}>
                    <Cover title={b.title} author={b.author} art={b.cover} width={44} showText={false} decorative />
                    <span className="recent__text">
                      <span className="t-label">{b.title}</span>
                      <span className="t-caption c-2">
                        {b.format} · {b.fileName}
                      </span>
                    </span>
                  </button>
                </li>
              ))}
            </ul>
          </>
        )}
        <p className="t-caption c-2 flow__note">
          Demonstração: o seletor mostra arquivos de exemplo. No Android, abre o seletor de arquivos do sistema.
        </p>
      </div>

      <BottomSheet
        open={pickerOpen}
        onClose={() => setPickerOpen(false)}
        title="Selecionar arquivo"
        description="Arquivos de exemplo · 3 livros e 4 casos de erro"
      >
        <ul className="picker" aria-label="Arquivos">
          {IMPORT_FILES.map((f) => (
            <li key={f.id}>
              <button type="button" className="picker__item" onClick={() => choose(f)}>
                <span className={`picker__ext ext-${f.ext.toLowerCase()}`} aria-hidden="true">
                  <FileText size={18} />
                  {f.ext}
                </span>
                <span className="picker__text">
                  <span className="t-body">{f.fileName}</span>
                  <span className="t-caption c-2">{formatSize(f.sizeKb)}</span>
                </span>
              </button>
            </li>
          ))}
        </ul>
      </BottomSheet>
    </div>
  );
}

const formatSize = (kb: number) => (kb >= 1024 ? `${(kb / 1024).toFixed(1).replace('.', ',')} MB` : `${kb} KB`);
