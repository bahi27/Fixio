import type { ComponentProps, ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { Statut } from './Statut';
import { useTitrePage } from './useTitrePage';

interface Cadre {
  /** Page d'où l'on vient : la liste, ou la demande pour une offre. */
  retour: { chemin: string; titre: string };
  /** Les mots de la personne : « Fuite sous l'évier », jamais « Détail ». */
  titre: string;
  /** Type, ville, date. Le type complète aussi le titre de l'onglet. */
  sousTitre: string[];
  statut?: ComponentProps<typeof Statut>['valeur'];
  children: ReactNode;
}

/**
 * Structure de toutes les pages de détail. Dans `children`, toujours le même ordre : prochaine étape,
 * résumé, sections, historique.
 */
export function PageDetail({ retour, titre, sousTitre, statut, children }: Cadre) {
  const enTete = useTitrePage([titre, ...sousTitre.slice(0, 1)].join(' · '));
  return (
    <div className="page-detail">
      <Link to={retour.chemin} className="retour-liste">
        {retour.titre}
      </Link>
      <div className="detail-titre">
        <h1 ref={enTete} tabIndex={-1}>
          {titre}
        </h1>
        {statut && <Statut valeur={statut} />}
      </div>
      <p className="detail-sous-titre">{sousTitre.join(' · ')}</p>
      {children}
    </div>
  );
}
