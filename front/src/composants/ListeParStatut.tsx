import type { ReactNode } from 'react';
import { useSearchParams } from 'react-router-dom';
import type { Filtres as Criteres } from '../api/client';
import type { Page } from '../api/schemas';
import { textes } from '../textes';
import { FiltreChoix, Filtres, useListeFiltree } from './Filtres';
import { Liste } from './Liste';
import { PageDeSection } from './PageDeSection';
import { LienVers } from './SuiteListeVide';

const { admin, listes: t, statuts } = textes;
const CRITERES = ['statut'] as const;

interface Proprietes<T> {
  cle: string;
  /** Adresse de la liste, pour retirer le filtre. */
  chemin: string;
  lire: (filtres: Criteres, page: number) => Promise<Page<T>>;
  choix: readonly (keyof typeof statuts)[];
  vide: string;
  siVide: ReactNode;
  children: (element: T) => ReactNode;
}

/** Liste de la personne avec un seul filtre, le statut. Sans rien à filtrer, il n'apparaît pas. */
export function ListeParStatut<T extends { id: number }>(proprietes: Proprietes<T>) {
  const { cle, chemin, lire, choix, vide, siVide, children } = proprietes;
  const requete = useListeFiltree(cle, CRITERES, lire);
  const filtree = useSearchParams()[0].has('statut');
  const toutAfficher = <LienVers chemin={chemin} texte={t.effacer} />;
  const etatVide = filtree ? { vide: t.sansResultat, siVide: toutAfficher } : { vide, siVide };
  return (
    <PageDeSection>
      {(filtree || requete.data?.total !== 0) && <FiltreStatut choix={choix} />}
      <Liste requete={requete} {...etatVide} grille>
        {children}
      </Liste>
    </PageDeSection>
  );
}

const FiltreStatut = ({ choix }: Pick<Proprietes<unknown>, 'choix'>) => (
  <Filtres>
    <FiltreChoix
      nom="statut"
      etiquette={admin.statut}
      options={choix.map((statut) => [statut, statuts[statut]] as const)}
    />
  </Filtres>
);
