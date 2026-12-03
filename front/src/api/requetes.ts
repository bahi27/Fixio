import { MutationCache, QueryClient } from '@tanstack/react-query';
import { ErreurApi } from './erreurs';

/** Clé de la session, rangée à part : elle survit à l'effacement des données. */
export const CLE_SESSION = ['session'];

/**
 * Cache des lectures. Après chaque action, réussie ou refusée, tout ce qui est affiché est relu : un
 * conflit montre ainsi la version à jour.
 */
export function creerRequetes(): QueryClient {
  const client: QueryClient = new QueryClient({
    mutationCache: new MutationCache({
      onSettled: () =>
        client.invalidateQueries({ predicate: (requete) => requete.queryKey[0] !== 'session' }),
    }),
    defaultOptions: {
      queries: { networkMode: 'always', retry: reessayer },
      mutations: { networkMode: 'always' },
    },
  });
  return client;
}

/** Un refus ne change pas si on insiste ; une panne peut être passagère. */
function reessayer(echecs: number, erreur: Error): boolean {
  const panne = erreur instanceof ErreurApi && (erreur.statut === 0 || erreur.statut >= 500);
  return panne && echecs < 1;
}
