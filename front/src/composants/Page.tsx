import type { ReactNode } from 'react';
import { useTitrePage } from './useTitrePage';

interface Proprietes {
  titre: string;
  /** Une ligne sous le titre : ce qu'on fait sur cette page. */
  description?: string;
  /** Classe de la page, pour une mise en page propre (accueil, connexion). */
  classe?: string;
  children: ReactNode;
}

/** Cadre d'une page : un seul h1, qui prend le focus quand on change de page. */
export function Page({ titre, description, classe, children }: Proprietes) {
  const enTete = useTitrePage(titre);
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
