/* Tela provisória das abas que ainda serão construídas.
   Diz com honestidade o que vem e em qual incremento — nada de
   botão "morto": o único botão leva ao guia de componentes. */

import type { ReactNode } from 'react';
import { Blocks, Check } from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import { Button } from '../components/controls';
import { TopBar } from '../components/layout';
import { useNav } from '../navigation/NavProvider';
import './TabPlaceholder.css';

interface Props {
  title: string;
  icon: LucideIcon;
  increment: number;
  upcoming: string[];
  children?: ReactNode;
}

export function TabPlaceholder({ title, icon: Icon, increment, upcoming, children }: Props) {
  const { push } = useNav();
  return (
    <div className="screen-scroll enter-fade">
      <TopBar title={title} large />
      <div className="screen-pad">
        <section className="soon">
          <div className="soon__head">
            <span className="soon__icon">
              <Icon size={22} />
            </span>
            <div>
              <p className="t-caption c-primary soon__tag">Incremento {increment}</p>
              <h2 className="t-headline">Esta tela está a caminho</h2>
            </div>
          </div>
          <ul className="soon__list">
            {upcoming.map((item) => (
              <li key={item} className="t-body c-2">
                <Check size={16} className="c-primary" />
                {item}
              </li>
            ))}
          </ul>
          <Button variant="tonal" icon={Blocks} block onClick={() => push({ name: 'components' })}>
            Ver guia de componentes
          </Button>
        </section>
        {children}
      </div>
    </div>
  );
}
