import type { ReactNode } from 'react';
import type { UseQueryResult } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import type { Page } from '../api/schemas';
import { textes } from '../textes';
import { Donnees } from './Donnees';

interface Proprietes<T> {
  requete: UseQueryResult<Page<T>>;
  vide: string;
  children: (element: T) => ReactNode;
}

/** Liste paginée. Le numéro de page est dans l'adresse : le retour arrière fonctionne. */
export function Liste<T extends { id: number }>({ requete, vide, children }: Proprietes<T>) {
  return (
    <Donnees requete={requete}>
      {(page) => (
        <>
          {page.elements.length === 0 && <p className="vide">{vide}</p>}
          <ul className="liste">
            {page.elements.map((element) => (
              <li key={element.id} className="carte">
                {children(element)}
              </li>
            ))}
          </ul>
          <Pagination page={page.page} total={Math.ceil(page.total / page.taille)} />
        </>
      )}
    </Donnees>
  );
}

function Pagination({ page, total }: { page: number; total: number }) {
  const { pagination, pagePrecedente, pageSuivante, position } = textes.commun;
  if (total <= 1 && page === 0) return null;
  return (
    <nav aria-label={pagination} className="pagination">
      {page > 0 && <Link to={`?page=${page}`}>{pagePrecedente}</Link>}
      <span>{position(page + 1, Math.max(total, page + 1))}</span>
      {page + 1 < total && <Link to={`?page=${page + 2}`}>{pageSuivante}</Link>}
    </nav>
  );
}
