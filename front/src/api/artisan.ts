import { z } from 'zod';
import { appeler, cheminFiltre, rien } from './client';
import type { Filtres } from './client';
import { ErreurApi } from './erreurs';
import {
  pageDe,
  schemaDemandeArtisan,
  schemaDemandeArtisanDetail,
  schemaDocument,
  schemaOffreArtisan,
  schemaProfilArtisan,
} from './schemas';
import type { MetierArtisan, MoyenPaiement, ProfilArtisan } from './schemas';

const RACINE = '/api/artisans/moi';

export interface NouveauProfil {
  nomAffichage: string;
  numeroSiret: string;
  villeIntervention: string;
  description: string | null;
}

export interface NouvelleOffre {
  prixProposeCentimes: number;
  dureeEstimeeHeures: number;
  dateExpiration: string;
  description: string | null;
}

/** Profil de l'artisan connecté, ou null s'il ne l'a pas encore créé. */
export async function lireProfil(): Promise<ProfilArtisan | null> {
  try {
    return await appeler('GET', `${RACINE}/profil`, { schema: schemaProfilArtisan });
  } catch (erreur) {
    if (erreur instanceof ErreurApi && erreur.statut === 404) return null;
    throw erreur;
  }
}

export const creerProfil = (corps: NouveauProfil) =>
  appeler('POST', `${RACINE}/profil`, { schema: schemaProfilArtisan, corps });

type ProfilModifiable = Pick<
  ProfilArtisan,
  'nomAffichage' | 'villeIntervention' | 'description' | 'disponible'
>;

/** Le serveur remplace les quatre valeurs : on renvoie aussi celles qui n'ont pas changé. */
export const modifierProfil = (profil: ProfilModifiable) => {
  const { nomAffichage, villeIntervention, description, disponible } = profil;
  const corps = { nomAffichage, villeIntervention, description, disponible };
  return appeler('PUT', `${RACINE}/profil`, { schema: schemaProfilArtisan, corps });
};

export const enregistrerMetiers = (specialites: MetierArtisan[]) =>
  appeler('PUT', `${RACINE}/profil/specialites`, {
    schema: schemaProfilArtisan,
    corps: { specialites },
  });

export const choisirMoyensPaiement = (moyensPaiement: MoyenPaiement[]) =>
  appeler('PUT', `${RACINE}/profil/moyens-paiement`, {
    schema: schemaProfilArtisan,
    corps: { moyensPaiement },
  });

const DOCUMENTS = `${RACINE}/profil/documents`;

export const lireMesDocuments = () =>
  appeler('GET', DOCUMENTS, { schema: z.array(schemaDocument) });

function envoyerVers(chemin: string, fichier: File) {
  const corps = new FormData();
  corps.append('fichier', fichier);
  return appeler('POST', chemin, { schema: schemaDocument, corps });
}

export const envoyerDocument = (fichier: File) => envoyerVers(DOCUMENTS, fichier);

/** L'attestation d'assurance s'envoie à tout moment et remplace la précédente. */
export const envoyerAttestation = (fichier: File) =>
  envoyerVers(`${DOCUMENTS}?assurance=true`, fichier);

export const retirerDocument = (id: number) =>
  appeler('DELETE', `${DOCUMENTS}/${id}`, { schema: rien });

export const demanderReexamen = () =>
  appeler('POST', `${RACINE}/profil/reexamen`, { schema: schemaProfilArtisan });

export const cheminPhotosArtisan = (demandeId: number) =>
  `${RACINE}/demandes/${demandeId}/pieces-jointes`;

export const lireDemandesDisponibles = (page: number) =>
  appeler('GET', `${RACINE}/demandes?page=${page}`, { schema: pageDe(schemaDemandeArtisan) });

export const lireDemandeDisponible = (id: number) =>
  appeler('GET', `${RACINE}/demandes/${id}`, { schema: schemaDemandeArtisanDetail });

export const proposerOffre = (demandeId: number, corps: NouvelleOffre) =>
  appeler('POST', `${RACINE}/demandes/${demandeId}/offres`, { schema: schemaOffreArtisan, corps });

export const lireMesOffres = (filtres: Filtres, page: number) =>
  appeler('GET', cheminFiltre(`${RACINE}/offres`, filtres, page), {
    schema: pageDe(schemaOffreArtisan),
  });

export const lireMonOffre = (id: number) =>
  appeler('GET', `${RACINE}/offres/${id}`, { schema: schemaOffreArtisan });

export const retirerOffre = (id: number) =>
  appeler('POST', `${RACINE}/offres/${id}/retrait`, { schema: schemaOffreArtisan });
