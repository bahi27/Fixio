import { z } from 'zod';
import { appeler } from './client';
import { pageDe, schemaArtisanAVerifier } from './schemas';

const RACINE = '/api/admin/artisans';

export const lireArtisansAVerifier = (page: number) =>
  appeler('GET', `${RACINE}?statut=EN_ATTENTE&page=${page}`, {
    schema: pageDe(schemaArtisanAVerifier),
  });

export const verifierArtisan = (profilId: number, statut: 'VERIFIE' | 'REFUSE') =>
  appeler('PUT', `${RACINE}/${profilId}/verification`, { schema: z.unknown(), corps: { statut } });
