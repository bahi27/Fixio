import type { ReactNode } from 'react';
import type { UseQueryResult } from '@tanstack/react-query';
import { Link, useLocation, useSearchParams } from 'react-router-dom';
import type { Page } from '../api/schemas';
import { textes } from '../textes';
import { Donnees } from './Donnees';

interface Proprietes<T> {
  requete: UseQueryResult<Page<T>>;
  vide: string;
  /** Bouton proposé quand la liste est vide : une liste vide n'est jamais une impasse. */
  siVide: ReactNode;
  /** Grille de cartes, ou cartes empilées pour les éléments plus longs. */
  grille?: boolean;
  /** Titre du groupe d'un élément, par exemple son jour : les éléments suivent l'ordre reçu. */
  groupe?: (element: T) => string;
  children: (element: T) => ReactNode;
}

/** Liste paginée. Le numéro de page est dans l'adresse : le retour arrière fonctionne. */
export function Liste<T extends { id: number }>(proprietes: Proprietes<T>) {
  const { requete, vide, siVide, grille = false, groupe, children } = proprietes;
  const classe = grille ? 'grille' : 'pile';
  return (
    <Donnees requete={requete}>
      {(page) => (
        <>
          {page.elements.length === 0 && <EtatVide texte={vide}>{siVide}</EtatVide>}
          <Groupes elements={page.elements} {...{ classe, groupe, children }} />
          <Pagination page={page.page} total={Math.ceil(page.total / page.taille)} />
        </>
      )}
    </Donnees>
  );
}

interface Contenu<T> {
  elements: T[];
  classe: string;
  children: (element: T) => ReactNode;
}

function Groupes<T extends { id: number }>(proprietes: Contenu<T> & Pick<Proprietes<T>, 'groupe'>) {
  const { elements, classe, groupe, children } = proprietes;
  if (!groupe) return <Elements {...{ elements, classe, children }} />;
  return parGroupe(elements, groupe).map(([titre, duGroupe]) => (
    <section key={titre} className="groupe-liste">
      <h2>{titre}</h2>
      <Elements elements={duGroupe} {...{ classe, children }} />
    </section>
  ));
}

function Elements<T extends { id: number }>({ elements, classe, children }: Contenu<T>) {
  return (
    <ul className={classe}>
      {elements.map((element) => (
        <li key={element.id}>{children(element)}</li>
      ))}
    </ul>
  );
}

function parGroupe<T>(elements: T[], groupe: (element: T) => string): [string, T[]][] {
  const groupes = new Map<string, T[]>();
  for (const element of elements) {
    const titre = groupe(element);
    groupes.set(titre, [...(groupes.get(titre) ?? []), element]);
  }
  return [...groupes];
}

/**
 * Rien à afficher, partout sur le site : une image décorative, une phrase courte et au plus un
 * bouton utile. Largeur et hauteur fixées : la page ne saute pas quand l'image arrive.
 */
export function EtatVide({ texte, children }: { texte: string; children?: ReactNode }) {
  return (
    <div className="etat-vide">
      <img src="/illustrations/liste-vide.svg" alt="" width={200} height={150} />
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
