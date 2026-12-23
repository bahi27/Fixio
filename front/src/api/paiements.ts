import { appeler } from './client';
import {
  pageDe,
  schemaPaiement,
  schemaPaiementDeLaMission,
  schemaSessionPaiement,
} from './schemas';
import type { Cote } from './echanges';

const paiement = (cote: Cote, missionId: number) =>
  `/api/${cote}/moi/missions/${missionId}/paiement`;

export const lirePaiement = (cote: Cote, missionId: number) =>
  appeler('GET', paiement(cote, missionId), { schema: schemaPaiementDeLaMission });

/** Au retour du prestataire : le serveur relit la session chez lui avant de répondre. */
export const verifierPaiement = (missionId: number) =>
  appeler('POST', `${paiement('clients', missionId)}/verification`, {
    schema: schemaPaiementDeLaMission,
  });

/** Ouvre la page de paiement du prestataire ; en simulation, le paiement est déjà reçu. */
export const payerMission = (missionId: number) =>
  appeler('POST', paiement('clients', missionId), { schema: schemaSessionPaiement });

export const confirmerFinPaiement = (missionId: number) =>
  appeler('POST', `${paiement('clients', missionId)}/fin`, { schema: schemaPaiement });

export const lirePaiementsArtisan = (page: number) =>
  appeler('GET', `/api/artisans/moi/paiements?page=${page}`, { schema: pageDe(schemaPaiement) });
