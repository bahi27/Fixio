import type { ComponentProps, ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { Details } from './Details';
import { Statut } from './Statut';

interface Proprietes {
  titre: string;
  lien: string;
  niveau?: 2 | 3;
  statut: ComponentProps<typeof Statut>['valeur'];
  /** L'essentiel seulement : le reste est sur la page de détail. */
  lignes: [string, ReactNode][];
  children?: ReactNode;
}

/** Carte d'une liste qui ouvre une page de détail. Aucune action : elles sont sur la page. */
export function CarteResume({ titre, lien, niveau = 2, statut, lignes, children }: Proprietes) {
  const Balise = niveau === 2 ? 'h2' : 'h3';
  return (
    <article className="offre carte-resume">
      <div className="ligne-titre">
        <Balise className="titre-lien">
          <Link to={lien}>{titre}</Link>
        </Balise>
        <Statut valeur={statut} />
      </div>
      {children}
      <Details lignes={lignes} />
    </article>
  );
}
