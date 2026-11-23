/* Barra de navegação inferior (padrão Material 3 / Android):
   ícone + rótulo, com "pílula" atrás do ícone ativo. */

import { Headphones, House, LibraryBig, UserRound } from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import type { TabId } from '../navigation/NavProvider';
import './BottomNav.css';

const ITEMS: Array<{ id: TabId; label: string; icon: LucideIcon }> = [
  { id: 'home', label: 'Início', icon: House },
  { id: 'library', label: 'Biblioteca', icon: LibraryBig },
  { id: 'player', label: 'Player', icon: Headphones },
  { id: 'profile', label: 'Perfil', icon: UserRound },
];

export function BottomNav({ active, onChange }: { active: TabId; onChange: (tab: TabId) => void }) {
  return (
    <nav className="bottomnav" aria-label="Navegação principal">
      {ITEMS.map(({ id, label, icon: Icon }) => {
        const isActive = id === active;
        return (
          <button
            key={id}
            type="button"
            className={`bottomnav__item ${isActive ? 'is-active' : ''}`}
            aria-current={isActive ? 'page' : undefined}
            onClick={() => onChange(id)}
          >
            <span className="bottomnav__pill">
              <Icon size={22} />
            </span>
            <span className="bottomnav__label">{label}</span>
          </button>
        );
      })}
    </nav>
  );
}
