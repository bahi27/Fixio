import { appeler } from './client';
import { schemaAccueilArtisan, schemaAccueilClient } from './schemas';

/** Tout l'accueil en un seul appel : le serveur lit chaque table une fois pour l'écran. */
export const lireAccueilClient = () =>
  appeler('GET', '/api/clients/moi/accueil', { schema: schemaAccueilClient });

export const lireAccueilArtisan = () =>
  appeler('GET', '/api/artisans/moi/accueil', { schema: schemaAccueilArtisan });
