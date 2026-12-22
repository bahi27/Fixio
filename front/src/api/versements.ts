import { appeler } from './client';
import { pageDe, schemaCompteVersement, schemaLienActivation, schemaVersement } from './schemas';

const COMPTE = '/api/artisans/moi/compte-versement';

export const lireCompteVersement = () => appeler('GET', COMPTE, { schema: schemaCompteVersement });

/** Crée le compte au besoin ; l'artisan s'inscrit ensuite sur la page du prestataire. */
export const activerCompteVersement = () =>
  appeler('POST', COMPTE, { schema: schemaLienActivation });

/** Au retour de l'inscription, l'état est relu chez le prestataire. */
export const actualiserCompteVersement = () =>
  appeler('POST', `${COMPTE}/actualisation`, { schema: schemaCompteVersement });

const VERSEMENTS = '/api/artisans/moi/versements';

export const lireVersement = (missionId: number) =>
  appeler('GET', `${VERSEMENTS}/${missionId}`, { schema: schemaVersement });

export const lireVersements = (page: number) =>
  appeler('GET', `${VERSEMENTS}?page=${page}`, { schema: pageDe(schemaVersement) });
