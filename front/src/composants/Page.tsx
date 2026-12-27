import type { ReactNode } from 'react';
import { useTitrePage } from './useTitrePage';

interface Proprietes {
  titre: string;
  /** Une ligne sous le titre : ce qu'on fait sur cette page. */
  description?: string;
  /** Classe de la page, pour une mise en page propre (accueil, connexion). */
  classe?: string;
  /** Bouton ou lien placé à côté du titre, à droite sur ordinateur, dessous sur téléphone. */
  action?: ReactNode;
  children: ReactNode;
}

/** Cadre d'une page : un seul h1, qui prend le focus quand on change de page. */
export function Page({ titre, description, classe, action, children }: Proprietes) {
  const enTete = useTitrePage(titre);
  const h1 = (
    <h1 ref={enTete} tabIndex={-1}>
      {titre}
    </h1>
  );
  return (
    <div className={classe}>
      <div className={action ? 'titre-et-action' : undefined}>
        {h1}
        {action}
      </div>
      {description && <p className="description-page">{description}</p>}
      {children}
    </div>
  );
}
