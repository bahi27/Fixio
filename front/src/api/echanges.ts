import { z } from 'zod';
import { appeler, rien } from './client';
import {
  pageDe,
  schemaAvis,
  schemaAvisAdmin,
  schemaAvisDeLaMission,
  schemaMessage,
  schemaMessageSignale,
  schemaNonLues,
  schemaNotification,
  schemaPreferences,
} from './schemas';
import type { Preferences } from './schemas';

/** Côté de la conversation : chacun passe par ses propres routes de mission. */
export type Cote = 'clients' | 'artisans';

const conversation = (cote: Cote, missionId: number) =>
  `/api/${cote}/moi/missions/${missionId}/messages`;
const avisClient = (missionId: number) => `/api/clients/moi/missions/${missionId}/avis`;
const NOTIFICATIONS = '/api/utilisateurs/moi/notifications';
const PREFERENCES = '/api/utilisateurs/moi/preferences-notification';

export const lireAvisDeLaMission = (missionId: number) =>
  appeler('GET', avisClient(missionId), { schema: schemaAvisDeLaMission });

export const donnerAvis = (missionId: number, note: number, commentaire: string) =>
  appeler('POST', avisClient(missionId), {
    schema: schemaAvis,
    corps: { note, commentaire: commentaire.trim() || null },
  });

export const lireAvisRecus = (page: number) =>
  appeler('GET', `/api/artisans/moi/avis?page=${page}`, { schema: pageDe(schemaAvis) });

export const lireMessages = (cote: Cote, missionId: number, page: number) =>
  appeler('GET', `${conversation(cote, missionId)}?page=${page}`, {
    schema: pageDe(schemaMessage),
  });

export const ecrireMessage = (cote: Cote, missionId: number, contenu: string) =>
  appeler('POST', conversation(cote, missionId), { schema: schemaMessage, corps: { contenu } });

export const signalerMessage = (cote: Cote, missionId: number, messageId: number) =>
  appeler('POST', `${conversation(cote, missionId)}/${messageId}/signalement`, {
    schema: schemaMessage,
  });

export const supprimerMessage = (cote: Cote, missionId: number, messageId: number) =>
  appeler('DELETE', `${conversation(cote, missionId)}/${messageId}`, { schema: schemaMessage });

export const lireNotifications = (page: number) =>
  appeler('GET', `${NOTIFICATIONS}?page=${page}`, { schema: pageDe(schemaNotification) });

export const compterNonLues = () =>
  appeler('GET', `${NOTIFICATIONS}/non-lues`, { schema: schemaNonLues });

export const marquerLue = (id: number) =>
  appeler('POST', `${NOTIFICATIONS}/${id}/lue`, { schema: schemaNotification });

export const toutMarquerLu = () => appeler('POST', `${NOTIFICATIONS}/lues`, { schema: rien });

export const lirePreferences = () => appeler('GET', PREFERENCES, { schema: schemaPreferences });

export const choisirPreferences = (preferences: Preferences) =>
  appeler('PUT', PREFERENCES, { schema: schemaPreferences, corps: preferences });

export const lireAvisAdmin = (page: number) =>
  appeler('GET', `/api/admin/avis?page=${page}`, { schema: pageDe(schemaAvisAdmin) });

export const masquerAvis = (id: number) =>
  appeler('POST', `/api/admin/avis/${id}/masquer`, { schema: schemaAvisAdmin });

export const lireMessagesSignales = (page: number) =>
  appeler('GET', `/api/admin/messages/signales?page=${page}`, {
    schema: pageDe(schemaMessageSignale),
  });

export const modererMessage = (id: number, action: 'masquer' | 'classer') =>
  appeler('POST', `/api/admin/messages/${id}/${action}`, { schema: z.unknown() });
