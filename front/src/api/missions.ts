import { z } from 'zod';
import { appeler, cheminFiltre } from './client';
import type { Filtres } from './client';
import { pageDe, schemaMission, schemaMissionArtisan, schemaMissionClient } from './schemas';

const CLIENT = '/api/clients/moi/missions';
const ARTISAN = '/api/artisans/moi/missions';

/** Après une action, la page relit la mission : la forme de la réponse n'est pas utilisée. */
const schemaAction = z.unknown();

export const lireMissionsClient = (filtres: Filtres, page: number) =>
  appeler('GET', cheminFiltre(CLIENT, filtres, page), { schema: pageDe(schemaMission) });

export const lireMissionClient = (id: number) =>
  appeler('GET', `${CLIENT}/${id}`, { schema: schemaMissionClient });

export const annulerMissionClient = (id: number) =>
  appeler('POST', `${CLIENT}/${id}/annulation`, { schema: schemaAction });

export const lireMissionsArtisan = (filtres: Filtres, page: number) =>
  appeler('GET', cheminFiltre(ARTISAN, filtres, page), { schema: pageDe(schemaMission) });

export const lireMissionArtisan = (id: number) =>
  appeler('GET', `${ARTISAN}/${id}`, { schema: schemaMissionArtisan });

export const planifierMission = (id: number, datePlanifiee: string) =>
  appeler('PUT', `${ARTISAN}/${id}/planification`, {
    schema: schemaAction,
    corps: { datePlanifiee },
  });

export const demarrerMission = (id: number) =>
  appeler('POST', `${ARTISAN}/${id}/demarrage`, { schema: schemaAction });

export const terminerMission = (id: number) =>
  appeler('POST', `${ARTISAN}/${id}/fin`, { schema: schemaAction });

export const annulerMissionArtisan = (id: number) =>
  appeler('POST', `${ARTISAN}/${id}/annulation`, { schema: schemaAction });

/** Paiement direct : chacun déclare sa part, ou l'annule. */
export const declarerPaiement = (cote: 'clients' | 'artisans', id: number, fait: boolean) => {
  const racine =
    cote === 'clients' ? `${CLIENT}/${id}/paiement-envoye` : `${ARTISAN}/${id}/paiement-recu`;
  return appeler(fait ? 'PUT' : 'DELETE', racine, { schema: schemaAction });
};
