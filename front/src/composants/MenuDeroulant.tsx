import { useEffect, useId, useRef, useState } from 'react';
import type { KeyboardEvent, ReactNode, RefObject } from 'react';

interface Proprietes {
  /** Nom lu du bouton : le bouton n'affiche qu'une image ou trois points. */
  libelle: string;
  bouton: ReactNode;
  classe?: string;
  children: ReactNode;
}

/**
 * Petit menu ouvert par un bouton : flèches pour se déplacer, Échap pour refermer et revenir au
 * bouton. Un lien choisi, un clic ailleurs ou la touche Tab le referment.
 */
export function MenuDeroulant({ libelle, bouton, classe, children }: Proprietes) {
  const [ouvert, setOuvert] = useState(false);
  const id = useId();
  const racine = useRef<HTMLDivElement>(null);
  useMenuOuvert(ouvert, racine, setOuvert);
  return (
    <div ref={racine} className={`menu-deroulant ${classe ?? ''}`} onKeyDown={clavier(setOuvert)}>
      <button {...attributs(id, ouvert)} onClick={() => setOuvert(!ouvert)}>
        <span className="menu-deroulant-image" aria-hidden="true">
          {bouton}
        </span>
        <span className="visuellement-cache">{libelle}</span>
      </button>
      <div id={id} {...liste(libelle, ouvert)}>
        {children}
      </div>
    </div>
  );
}

const attributs = (id: string, ouvert: boolean) => ({
  type: 'button' as const,
  className: 'menu-deroulant-bouton',
  'aria-haspopup': 'menu' as const,
  'aria-expanded': ouvert,
  'aria-controls': id,
});

const liste = (libelle: string, ouvert: boolean) => ({
  role: 'menu' as const,
  'aria-label': libelle,
  className: 'menu-deroulant-liste',
  hidden: !ouvert,
});

const entrees = (racine: Element | null) =>
  Array.from(racine?.querySelectorAll<HTMLElement>('[role="menuitem"]') ?? []);

const clavier = (setOuvert: (ouvert: boolean) => void) => (evenement: KeyboardEvent) => {
  const tous = entrees(evenement.currentTarget);
  const position = tous.indexOf(document.activeElement as HTMLElement);
  const deplacement = { ArrowDown: 1, ArrowUp: -1 }[evenement.key];
  if (deplacement !== undefined && position >= 0) {
    evenement.preventDefault();
    tous[(position + deplacement + tous.length) % tous.length]?.focus();
  } else if (evenement.key === 'Escape') {
    setOuvert(false);
    evenement.currentTarget.querySelector<HTMLElement>('.menu-deroulant-bouton')?.focus();
  } else if (evenement.key === 'Tab') {
    setOuvert(false);
  }
};

/** Ouvert : le focus va sur la première entrée ; un clic ailleurs ou sur une entrée le referme. */
function useMenuOuvert(
  ouvert: boolean,
  racine: RefObject<HTMLDivElement | null>,
  setOuvert: (ouvert: boolean) => void,
) {
  useEffect(() => {
    if (!ouvert) return undefined;
    entrees(racine.current)[0]?.focus();
    const surClic = (evenement: MouseEvent) => {
      const cible = evenement.target as Element;
      if (!racine.current?.contains(cible) || cible.closest('a, [role="menuitem"]'))
        setOuvert(false);
    };
    document.addEventListener('click', surClic);
    return () => document.removeEventListener('click', surClic);
  }, [ouvert, racine, setOuvert]);
}
