import { z } from 'zod';
import { appeler, cheminFiltre as chemin } from './client';
import type { Filtres } from './client';
import {
  pageDe,
  schemaArtisanAVerifier,
  schemaCompte,
  schemaFicheCompte,
  schemaDemandeAdmin,
  schemaDocument,
  schemaInvitationEnvoyable,
  schemaEvenementAudit,
  schemaMission,
  schemaOffreAdmin,
  schemaPaiementAdmin,
  schemaPaiementEnTrop,
  schemaCompteVersementAdmin,
  schemaVersementAdmin,
} from './schemas';

const RACINE = '/api/admin';
const ARTISANS = `${RACINE}/artisans`;

export const lireArtisansAVerifier = (page: number) =>
  appeler('GET', `${ARTISANS}?statut=EN_ATTENTE&page=${page}`, {
    schema: pageDe(schemaArtisanAVerifier),
  });

export const lireArtisan = (profilId: number) =>
  appeler('GET', `${ARTISANS}/${profilId}`, { schema: schemaArtisanAVerifier });

export const approuverArtisan = (profilId: number) =>
  appeler('PUT', `${ARTISANS}/${profilId}/verification`, {
    schema: z.unknown(),
    corps: { statut: 'VERIFIE' },
  });

export const refuserArtisan = (profilId: number, motif: string) =>
  appeler('PUT', `${ARTISANS}/${profilId}/verification`, {
    schema: z.unknown(),
    corps: { statut: 'REFUSE', motif },
  });

export const lireDocumentsArtisan = (profilId: number) =>
  appeler('GET', `${ARTISANS}/${profilId}/documents`, { schema: z.array(schemaDocument) });

/** Lien de téléchargement : le cookie de session part avec, le fichier arrive en pièce jointe. */
export const cheminDocument = (profilId: number, documentId: number) =>
  `${ARTISANS}/${profilId}/documents/${documentId}/contenu`;

export const lireComptes = (filtres: Filtres, page: number) =>
  appeler('GET', chemin(`${RACINE}/utilisateurs`, filtres, page), {
    schema: pageDe(schemaCompte),
  });

export const lireCompte = (id: number) =>
  appeler('GET', `${RACINE}/utilisateurs/${id}`, { schema: schemaFicheCompte });

export const suspendreCompte = (id: number, motif: string | null) =>
  appeler('POST', `${RACINE}/utilisateurs/${id}/suspension`, {
    schema: schemaFicheCompte,
    corps: { motif },
  });

export const reactiverCompte = (id: number) =>
  appeler('POST', `${RACINE}/utilisateurs/${id}/reactivation`, { schema: schemaFicheCompte });

export const lireDemandesAdmin = (filtres: Filtres, page: number) =>
  appeler('GET', chemin(`${RACINE}/demandes`, filtres, page), {
    schema: pageDe(schemaDemandeAdmin),
  });

export const masquerDemande = (id: number, motif: string | null) =>
  appeler('POST', `${RACINE}/demandes/${id}/masquage`, {
    schema: schemaDemandeAdmin,
    corps: { motif },
  });

export const demasquerDemande = (id: number) =>
  appeler('POST', `${RACINE}/demandes/${id}/demasquage`, { schema: schemaDemandeAdmin });

export const lireOffresAdmin = (filtres: Filtres, page: number) =>
  appeler('GET', chemin(`${RACINE}/offres`, filtres, page), { schema: pageDe(schemaOffreAdmin) });

export const lireMissionsAdmin = (filtres: Filtres, page: number) =>
  appeler('GET', chemin(`${RACINE}/missions`, filtres, page), { schema: pageDe(schemaMission) });

export const annulerMissionAdmin = (id: number, motif: string) =>
  appeler('POST', `${RACINE}/missions/${id}/annulation`, {
    schema: schemaMission,
    corps: { motif },
  });

export const lireJournal = (filtres: Filtres, page: number) =>
  appeler('GET', chemin(`${RACINE}/audit`, filtres, page), {
    schema: pageDe(schemaEvenementAudit),
  });

export const lirePaiementsAdmin = (filtres: Filtres, page: number) =>
  appeler('GET', chemin(`${RACINE}/paiements`, filtres, page), {
    schema: pageDe(schemaPaiementAdmin),
  });

export const lirePaiementAdmin = (id: number) =>
  appeler('GET', `${RACINE}/paiements/${id}`, { schema: schemaPaiementAdmin });

export const libererPaiement = (id: number) =>
  appeler('POST', `${RACINE}/paiements/${id}/liberation`, { schema: schemaPaiementAdmin });

export const rembourserPaiement = (id: number) =>
  appeler('POST', `${RACINE}/paiements/${id}/remboursement`, { schema: schemaPaiementAdmin });

export const lirePaiementsEnTrop = (page: number) =>
  appeler('GET', `${RACINE}/paiements/en-trop?page=${page}`, {
    schema: pageDe(schemaPaiementEnTrop),
  });

export const rembourserEnTrop = (id: number) =>
  appeler('POST', `${RACINE}/paiements/en-trop/${id}/remboursement`, {
    schema: schemaPaiementEnTrop,
  });

export const lireComptesVersement = (filtres: Filtres, page: number) =>
  appeler('GET', chemin(`${RACINE}/comptes-versement`, filtres, page), {
    schema: pageDe(schemaCompteVersementAdmin),
  });

export const lireVersementsAdmin = (filtres: Filtres, page: number) =>
  appeler('GET', chemin(`${RACINE}/versements`, filtres, page), {
    schema: pageDe(schemaVersementAdmin),
  });

export const relancerVersement = (id: number) =>
  appeler('POST', `${RACINE}/versements/${id}/relance`, { schema: schemaVersementAdmin });

export const annulerVersement = (id: number) =>
  appeler('POST', `${RACINE}/versements/${id}/annulation`, { schema: schemaVersementAdmin });

export interface FicheInvitation {
  numeroSiret: string;
  telephone: string;
  nomAffichage: string;
  villeIntervention: string;
  specialiteId: number;
}

export const inviterArtisan = (corps: FicheInvitation) =>
  appeler('POST', `${RACINE}/invitations`, { schema: schemaInvitationEnvoyable, corps });
