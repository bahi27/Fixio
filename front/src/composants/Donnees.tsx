import type { ReactNode } from 'react';
import type { UseQueryResult } from '@tanstack/react-query';
import { messageDe } from '../api/erreurs';
import { textes } from '../textes';
import { Bouton } from './Bouton';
import { Icone } from './Icone';

interface Proprietes<T> {
  requete: UseQueryResult<T>;
  children: (donnees: T) => ReactNode;
}

/** Chargement et erreur de toute lecture : une page n'écrit que son cas réussi. */
export function Donnees<T>({ requete, children }: Proprietes<T>) {
  if (requete.isSuccess) return <>{children(requete.data)}</>;
  if (requete.isPending) return <Chargement />;
  return (
    <div role="alert" className="alerte">
      <p className="avec-erreur">
        <Icone nom="alerte" />
        {messageDe(requete.error)}
      </p>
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

export function Chargement() {
  return (
    <p role="status" className="chargement">
      {textes.commun.chargement}
    </p>
  );
}
