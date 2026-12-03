import type { ReactNode } from 'react';
import type { UseQueryResult } from '@tanstack/react-query';
import { messageDe } from '../api/erreurs';
import { textes } from '../textes';
import { Bouton } from './Bouton';

interface Proprietes<T> {
  requete: UseQueryResult<T>;
  children: (donnees: T) => ReactNode;
}

/** Chargement et erreur de toute lecture : une page n'écrit que son cas réussi. */
export function Donnees<T>({ requete, children }: Proprietes<T>) {
  if (requete.isSuccess) return <>{children(requete.data)}</>;
  if (requete.isPending) return <p role="status">{textes.commun.chargement}</p>;
  return (
    <div role="alert" className="alerte">
      <p>{messageDe(requete.error)}</p>
      <Bouton
        apparence="secondaire"
        enCours={requete.isFetching}
        onClick={() => void requete.refetch()}
      >
        {textes.commun.reessayer}
      </Bouton>
    </div>
  );
}
