import type { ReactNode } from 'react';
import type { UseQueryResult } from '@tanstack/react-query';
import { Link, useLocation, useSearchParams } from 'react-router-dom';
import type { Page } from '../api/schemas';
import { textes } from '../textes';
import { Donnees } from './Donnees';
import { Icone } from './Icone';

interface Proprietes<T> {
  requete: UseQueryResult<Page<T>>;
  vide: string;
  /** Bouton proposé quand la liste est vide : une liste vide n'est jamais une impasse. */
  siVide: ReactNode;
  /** Grille de cartes, ou cartes empilées pour les éléments plus longs. */
  grille?: boolean;
  children: (element: T) => ReactNode;
}

/** Liste paginée. Le numéro de page est dans l'adresse : le retour arrière fonctionne. */
export function Liste<T extends { id: number }>(proprietes: Proprietes<T>) {
  const { requete, vide, siVide, grille = false, children } = proprietes;
  return (
    <Donnees requete={requete}>
      {(page) => (
        <>
          {page.elements.length === 0 && <EtatVide texte={vide}>{siVide}</EtatVide>}
          <ul className={grille ? 'grille' : 'pile'}>
            {page.elements.map((element) => (
              <li key={element.id}>{children(element)}</li>
            ))}
          </ul>
          <Pagination page={page.page} total={Math.ceil(page.total / page.taille)} />
        </>
      )}
    </Donnees>
  );
}

export function EtatVide({ texte, children }: { texte: string; children?: ReactNode }) {
  return (
    <div className="etat-vide">
      <Icone nom="boite" />
      <p className="vide">{texte}</p>
      {children}
    </div>
  );
}

function Pagination({ page, total }: { page: number; total: number }) {
  const { pagination, pagePrecedente, pageSuivante, position } = textes.commun;
  const vers = useVersPage();
  if (total <= 1 && page === 0) return null;
  return (
    <nav aria-label={pagination} className="pagination">
      {page > 0 && <Link to={vers(page)}>{pagePrecedente}</Link>}
      <span>{position(page + 1, Math.max(total, page + 1))}</span>
      {page + 1 < total && <Link to={vers(page + 2)}>{pageSuivante}</Link>}
    </nav>
  );
}

/** Lien vers une autre page ; il garde les critères de recherche et la section affichée. */
function useVersPage() {
  const [parametres] = useSearchParams();
  const { hash } = useLocation();
  return (numero: number) => {
    const suite = new URLSearchParams(parametres);
    suite.set('page', String(numero));
    return { search: suite.toString(), hash };
  };
}
