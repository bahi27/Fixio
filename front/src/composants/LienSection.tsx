import { Link, useLocation } from 'react-router-dom';
import type { Apparence } from './Bouton';

interface Proprietes {
  /** Identifiant d'une section de la page, par exemple `messages`. */
  section: string;
  texte: string;
  apparence?: Apparence;
}

/** Bouton qui ouvre une section de la page de détail ; il garde les critères de l'adresse. */
export function LienSection({ section, texte, apparence = 'principal' }: Proprietes) {
  const { search } = useLocation();
  return (
    <Link to={{ search, hash: section }} className={`bouton bouton-${apparence}`}>
      {texte}
    </Link>
  );
}
