import { useId } from 'react';
import type { FormEvent, ReactNode } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useSearchParams } from 'react-router-dom';
import type { Filtres as Criteres } from '../api/client';
import type { Page } from '../api/schemas';
import { textes } from '../textes';
import { Bouton } from './Bouton';
import { usePage } from './parametres';

/** Critères lus dans l'adresse, sans le numéro de page : seuls ceux qui sont renseignés. */
export function useFiltres(noms: readonly string[]): Criteres {
  const [parametres] = useSearchParams();
  const criteres: Criteres = {};
  for (const nom of noms) {
    const valeur = parametres.get(nom)?.trim();
    if (valeur) criteres[nom] = valeur;
  }
  return criteres;
}

/**
 * Formulaire de recherche : les critères vont dans l'adresse, le retour arrière les retrouve. Une
 * nouvelle recherche repart de la première page.
 */
export function Filtres({ children }: { children: ReactNode }) {
  const [, setParametres] = useSearchParams();
  const soumettre = (evenement: FormEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const criteres = new URLSearchParams();
    for (const [nom, valeur] of new FormData(evenement.currentTarget)) {
      if (typeof valeur === 'string' && valeur.trim()) criteres.set(nom, valeur.trim());
    }
    setParametres(criteres);
  };
  return (
    <form role="search" aria-label={textes.admin.filtres} className="filtres" onSubmit={soumettre}>
      {children}
      <Bouton type="submit" apparence="secondaire">
        {textes.admin.filtrer}
      </Bouton>
    </form>
  );
}

interface Choix {
  nom: string;
  etiquette: string;
  options: readonly (readonly [valeur: string, libelle: string])[];
}

/** Liste déroulante d'un critère ; le premier choix, vide, ne filtre rien. */
export function FiltreChoix({ nom, etiquette, options }: Choix) {
  const id = useId();
  const choisi = useSearchParams()[0].get(nom) ?? '';
  return (
    <div className="champ">
      <label htmlFor={id}>{etiquette}</label>
      {/* La clé remet la liste à jour quand un lien retire le filtre. */}
      <select key={choisi} id={id} name={nom} defaultValue={choisi}>
        <option value="">{textes.admin.tous}</option>
        {options.map(([valeur, libelle]) => (
          <option key={valeur} value={valeur}>
            {libelle}
          </option>
        ))}
      </select>
    </div>
  );
}

interface Saisie {
  nom: string;
  etiquette: string;
  aide?: string;
  type?: 'text' | 'email' | 'date' | 'number';
}

export function FiltreSaisie({ nom, etiquette, aide, type = 'text' }: Saisie) {
  const id = useId();
  const [parametres] = useSearchParams();
  return (
    <div className="champ">
      <label htmlFor={id}>{etiquette}</label>
      <input
        {...{ id, type, name: nom, defaultValue: parametres.get(nom) ?? '' }}
        aria-describedby={aide && `${id}-aide`}
      />
      {aide && (
        <p id={`${id}-aide`} className="discret">
          {aide}
        </p>
      )}
    </div>
  );
}

/** Lecture paginée filtrée par l'adresse ; la page affichée reste à l'écran pendant le chargement. */
export function useListeFiltree<T>(
  cle: string,
  noms: readonly string[],
  lire: (filtres: Criteres, page: number) => Promise<Page<T>>,
) {
  const page = usePage();
  const filtres = useFiltres(noms);
  return useQuery({
    queryKey: [cle, filtres, page],
    queryFn: () => lire(filtres, page),
    placeholderData: keepPreviousData,
  });
}
