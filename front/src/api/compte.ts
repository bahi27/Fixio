import { z } from 'zod';
import { appeler, oublierJetonCsrf, rien } from './client';
import { ErreurApi } from './erreurs';
import { schemaAdresse, schemaSession, schemaUtilisateur } from './schemas';
import type { Adresse, Role, Utilisateur } from './schemas';

export interface Inscription {
  email: string;
  motDePasse: string;
  nom: string;
  prenom: string;
  telephone: string | null;
  role: Exclude<Role, 'ADMIN'>;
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
    entetes: { 'X-Fixio-Client': 'web' },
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

export const lireAdresses = () =>
  appeler('GET', '/api/utilisateurs/moi/adresses', { schema: z.array(schemaAdresse) });

export const creerAdresse = (adresse: NouvelleAdresse) =>
  appeler('POST', '/api/utilisateurs/moi/adresses', {
    schema: schemaAdresse,
    corps: { ...adresse, pays: 'France', parDefaut: false },
  });
