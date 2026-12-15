import { useCallback, useEffect, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import { useLocation } from 'react-router-dom';
import { Icone } from './Icone';
import { ContexteAnnonce } from './annonce';
import type { Annoncer } from './annonce';

interface Annonce {
  texte: string;
  chemin: string;
  ton: 'reussite' | 'alerte';
}

/** Résultat d'une action, en haut de la page. Il disparaît quand on change de page. */
export function ZoneAnnonce({ children }: { children: ReactNode }) {
  const { pathname } = useLocation();
  const [annonce, setAnnonce] = useState<Annonce | null>(null);
  const annoncer = useCallback<Annoncer>(
    (texte, options = {}) => {
      const { chemin = pathname, ton = 'reussite' } = options;
      setAnnonce({ texte, chemin, ton });
    },
    [pathname],
  );
  const visible = annonce?.chemin === pathname ? annonce : null;
  useEffect(() => () => setAnnonce((ancienne) => sauf(ancienne, pathname)), [pathname]);
  return (
    <ContexteAnnonce.Provider value={annoncer}>
      <div role="status">{visible && <Message annonce={visible} />}</div>
      {children}
    </ContexteAnnonce.Provider>
  );
}

/** Le bouton utilisé a souvent disparu : le message reprend le focus. */
function Message({ annonce }: { annonce: Annonce }) {
  const bloc = useRef<HTMLParagraphElement>(null);
  const erreur = annonce.ton === 'alerte';
  useEffect(() => bloc.current?.focus(), [annonce]);
  return (
    <p ref={bloc} tabIndex={-1} className={`${annonce.ton} ${erreur ? 'avec-erreur' : ''}`}>
      {erreur && <Icone nom="alerte" />}
      {annonce.texte}
    </p>
  );
}

/** Oublie un message en quittant sa page, mais garde celui destiné à la page suivante. */
function sauf(annonce: Annonce | null, cheminQuitte: string): Annonce | null {
  return annonce?.chemin === cheminQuitte ? null : annonce;
}
