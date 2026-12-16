import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { textes } from '../textes';
import { Icone } from './Icone';
import type { Etape } from './prochaineEtape';

interface Proprietes<Action extends string> {
  etape: Etape<Action>;
  /** Le bouton qui lance l'action. Un bouton qui mène ailleurs, lui, est affiché ici. */
  children?: (action: Action) => ReactNode;
}

/** Tout en haut d'une page de détail : ce que la personne doit faire, et un seul bouton. */
export function BoiteEtape<Action extends string = never>({
  etape: { titre, explication, bouton },
  children,
}: Proprietes<Action>) {
  return (
    <section className="prochaine-etape" aria-labelledby="titre-etape">
      <Icone nom={bouton ? 'drapeau' : 'coche'} />
      <div>
        <h2 id="titre-etape">{textes.detail.prochaineEtape}</h2>
        <p className="etape-titre">{titre}</p>
        <p>{explication}</p>
      </div>
      {bouton && ('vers' in bouton ? <Lien {...bouton} /> : children?.(bouton.action))}
    </section>
  );
}

const Lien = ({ vers, libelle }: { vers: string; libelle: string }) => (
  <Link to={vers} className="bouton bouton-principal">
    {libelle}
  </Link>
);
