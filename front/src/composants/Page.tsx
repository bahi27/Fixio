import { useEffect, useRef } from 'react';
import type { ReactNode } from 'react';
import { textes } from '../textes';

let premiereVisite = true;

/** Cadre d'une page : un seul h1, qui prend le focus quand on change de page. */
interface Proprietes {
  titre: string;
  /** Une ligne sous le titre : ce qu'on fait sur cette page. */
  description?: string;
  /** Classe de la page, pour une mise en page propre (accueil, connexion). */
  classe?: string;
  children: ReactNode;
}

export function Page({ titre, description, classe, children }: Proprietes) {
  const enTete = useRef<HTMLHeadingElement>(null);
  useEffect(() => {
    if (!premiereVisite) enTete.current?.focus();
    premiereVisite = false;
  }, []);
  useEffect(() => {
    document.title = `${titre} – ${textes.commun.marque}`;
  }, [titre]);
  return (
    <div className={classe}>
      <h1 ref={enTete} tabIndex={-1}>
        {titre}
      </h1>
      {description && <p className="description-page">{description}</p>}
      {children}
    </div>
  );
}
