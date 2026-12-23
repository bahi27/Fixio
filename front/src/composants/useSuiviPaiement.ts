import { useQuery } from '@tanstack/react-query';
import { useSearchParams } from 'react-router-dom';
import type { Cote } from '../api/echanges';
import { lirePaiement, verifierPaiement } from '../api/paiements';

/** Après le retour du prestataire, la page relit l'état jusqu'à la confirmation. */
const RELECTURE_MS = 3000;

/**
 * Paiement de la mission ; `retour` quand la personne revient de la page du prestataire. Au retour,
 * le serveur relit la session chez le prestataire : le navigateur ne décide jamais du paiement.
 */
export function useSuiviPaiement(cote: Cote, missionId: number) {
  const [parametres] = useSearchParams();
  const retour = parametres.get('paiement') === 'retour';
  const requete = useQuery({
    queryKey: ['paiement', cote, missionId],
    queryFn: () =>
      retour && cote === 'clients' ? verifierPaiement(missionId) : lirePaiement(cote, missionId),
    refetchInterval: ({ state }) =>
      retour && state.data?.paiement?.statut === 'EN_ATTENTE' ? RELECTURE_MS : false,
  });
  return { requete, retour };
}
