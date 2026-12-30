import { z } from 'zod';
import { appeler, oublierJetonCsrf, rien } from './client';
import { ErreurApi } from './erreurs';
import {
  schemaAdresse,
  schemaInvitation,
  schemaProfil,
  schemaSession,
  schemaUtilisateur,
} from './schemas';
import type { Adresse, Role, Utilisateur } from './schemas';

export interface Inscription {
  email: string;
  motDePasse: string;
  nom: string;
  prenom: string;
  telephone: string | null;
  role: Exclude<Role, 'ADMIN'>;
}

export interface AcceptationInvitation {
  jeton: string;
  email: string;
  motDePasse: string;
  nom: string;
  prenom: string;
  tarifHoraireIndicatifCentimes: number;
  anneesExperience: number;
}

export type NouvelleAdresse = Pick<Adresse, 'rue' | 'codePostal' | 'ville'>;

/** Utilisateur de la session en cours, ou null pour un visiteur. */
export async function lireSession(): Promise<Utilisateur | null> {
  try {
    const options = { schema: schemaSession, sansSession: true };
    return (await appeler('GET', '/api/auth/session', options)).utilisateur;
  } catch (erreur) {
    if (erreur instanceof ErreurApi && erreur.statut === 401) return null;
    throw erreur;
  }
}

/** L'en-tête demande au serveur un cookie HttpOnly : aucun jeton ne passe par les scripts. */
export async function connecter(email: string, motDePasse: string): Promise<Utilisateur> {
  const options = {
    schema: schemaSession,
    corps: { email, motDePasse },
    entetes: { 'X-Bahi27-Client': 'web' },
    sansSession: true,
  };
  const { utilisateur } = await appeler('POST', '/api/auth/connexion', options);
  oublierJetonCsrf();
  return utilisateur;
}

export async function deconnecter(): Promise<void> {
  await appeler('POST', '/api/auth/deconnexion', { schema: rien });
  oublierJetonCsrf();
}

export const inscrire = (corps: Inscription) =>
  appeler('POST', '/api/auth/inscription', { schema: schemaUtilisateur, corps, sansSession: true });

export const lireInvitation = (jeton: string) =>
  appeler('POST', '/api/auth/invitation', {
    schema: schemaInvitation,
    corps: { jeton },
    sansSession: true,
  });

export const accepterInvitation = (corps: AcceptationInvitation) =>
  appeler('POST', '/api/auth/invitation/acceptation', { schema: rien, corps, sansSession: true });

export const lireAdresses = () =>
  appeler('GET', '/api/utilisateurs/moi/adresses', { schema: z.array(schemaAdresse) });

/** Par défaut, celle qu'on propose en premier pour une nouvelle demande. */
export const creerAdresse = (adresse: NouvelleAdresse, parDefaut = false) =>
  appeler('POST', '/api/utilisateurs/moi/adresses', {
    schema: schemaAdresse,
    corps: { ...adresse, pays: 'France', parDefaut },
  });

/** Réponse 202 sans contenu. */
const accepte = z.null();

/** Toujours accepté : la réponse ne dit jamais si l'adresse a un compte. */
export const demanderReinitialisation = (email: string) =>
  appeler('POST', '/api/auth/mot-de-passe-oublie', {
    schema: accepte,
    corps: { email },
    sansSession: true,
  });

export const reinitialiserMotDePasse = (jeton: string, motDePasse: string) =>
  appeler('POST', '/api/auth/reinitialisation', {
    schema: rien,
    corps: { jeton, motDePasse },
    sansSession: true,
  });

export const confirmerEmail = (jeton: string) =>
  appeler('POST', '/api/auth/confirmation-email', {
    schema: rien,
    corps: { jeton },
    sansSession: true,
  });

export const renvoyerConfirmation = () =>
  appeler('POST', '/api/utilisateurs/moi/confirmation-email', { schema: accepte });

export const lireProfil = () => appeler('GET', '/api/utilisateurs/moi', { schema: schemaProfil });

/** Définitif : le serveur efface le cookie de session. */
export async function supprimerCompte(motDePasse: string): Promise<void> {
  await appeler('POST', '/api/utilisateurs/moi/suppression', {
    schema: rien,
    corps: { motDePasse },
  });
  oublierJetonCsrf();
}

/** Téléchargé par un simple lien : le cookie de session part avec la requête. */
export const CHEMIN_EXPORT = '/api/utilisateurs/moi/export';

/** Nom, prénom et téléphone ; l'adresse e-mail envoyée reste celle du compte. */
export const modifierIdentite = (
  identite: Pick<Utilisateur, 'email' | 'nom' | 'prenom' | 'telephone'>,
) => appeler('PUT', '/api/utilisateurs/moi', { schema: schemaUtilisateur, corps: identite });

const PHOTO = '/api/utilisateurs/moi/photo';

export function envoyerPhotoProfil(fichier: File) {
  const corps = new FormData();
  corps.append('fichier', fichier);
  return appeler('POST', PHOTO, { schema: schemaUtilisateur, corps });
}

export const retirerPhotoProfil = () => appeler('DELETE', PHOTO, { schema: rien });

/** 202 : l'adresse du compte ne change qu'au clic sur le lien envoyé à la nouvelle. */
export const changerEmail = (email: string, motDePasse: string) =>
  appeler('POST', '/api/utilisateurs/moi/email', { schema: accepte, corps: { email, motDePasse } });

/** Le serveur ferme toutes les sessions, celle-ci comprise. */
export async function changerMotDePasse(ancienMotDePasse: string, nouveauMotDePasse: string) {
  await appeler('PUT', '/api/utilisateurs/moi/mot-de-passe', {
    schema: rien,
    corps: { ancienMotDePasse, nouveauMotDePasse },
  });
  oublierJetonCsrf();
}
