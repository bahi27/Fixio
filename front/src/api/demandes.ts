import { z } from 'zod';
import { appeler, cheminFiltre, rien } from './client';
import type { Filtres } from './client';
import { pageDe, schemaAcceptation, schemaDemande, schemaOffreRecue, schemaPhoto } from './schemas';
import type { Urgence } from './schemas';

const RACINE = '/api/clients/moi/demandes';

export interface NouvelleDemande {
  specialiteId: number;
  adresseId: number;
  titre: string;
  description: string;
  budgetMinCentimes: number | null;
  budgetMaxCentimes: number | null;
  urgence: Urgence;
  dateInterventionSouhaitee: string;
  precisionMetier: string | null;
}

export const cheminPhotos = (demandeId: number) => `${RACINE}/${demandeId}/pieces-jointes`;

export const lireDemandes = (filtres: Filtres, page: number) =>
  appeler('GET', cheminFiltre(RACINE, filtres, page), { schema: pageDe(schemaDemande) });

export const lireDemande = (id: number) =>
  appeler('GET', `${RACINE}/${id}`, { schema: schemaDemande });

export const creerDemande = (corps: NouvelleDemande) =>
  appeler('POST', RACINE, { schema: schemaDemande, corps });

export const publierDemande = (id: number) =>
  appeler('POST', `${RACINE}/${id}/publication`, { schema: schemaDemande });

export const annulerDemande = (id: number) =>
  appeler('POST', `${RACINE}/${id}/annulation`, { schema: schemaDemande });

export const lirePhotos = (demandeId: number) =>
  appeler('GET', cheminPhotos(demandeId), { schema: z.array(schemaPhoto) });

export function ajouterPhoto(demandeId: number, fichier: File) {
  const corps = new FormData();
  corps.append('fichier', fichier);
  return appeler('POST', cheminPhotos(demandeId), { schema: schemaPhoto, corps });
}

export const supprimerPhoto = (demandeId: number, photoId: number) =>
  appeler('DELETE', `${cheminPhotos(demandeId)}/${photoId}`, { schema: rien });

export const lireOffresRecues = (demandeId: number, page: number) =>
  appeler('GET', `${RACINE}/${demandeId}/offres?page=${page}`, {
    schema: pageDe(schemaOffreRecue),
  });

export const lireOffreRecue = (demandeId: number, offreId: number) =>
  appeler('GET', `${RACINE}/${demandeId}/offres/${offreId}`, { schema: schemaOffreRecue });

export const accepterOffre = (demandeId: number, offreId: number) =>
  appeler('POST', `${RACINE}/${demandeId}/offres/${offreId}/acceptation`, {
    schema: schemaAcceptation,
  });
