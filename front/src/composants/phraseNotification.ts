import type { Notification, Role } from '../api/schemas';
import { formaterHeure, formaterJour, formaterPrixCourt } from '../format';
import { textes } from '../textes';

const { notifications: t } = textes;
const p = t.phrases;

/** Ce que dit une notification : une phrase avec le nom et le prix, puis une ligne de détail. */
export interface Phrase {
  phrase: string;
  detail: string | null;
}

/**
 * Le serveur relit les détails à chaque affichage et les omet quand on n'y a pas droit : la phrase
 * reste juste sans eux. L'artisan ne reçoit jamais le prénom du client dans cette liste.
 */
export function phraseNotification(notification: Notification, role: Role): Phrase {
  const { type, nom, titre } = notification;
  const pour = titre ? t.pour(titre) : null;
  if (type === 'NOUVELLE_OFFRE') return { phrase: phraseOffre(notification), detail: pour };
  if (type === 'NOUVEAU_MESSAGE') return phraseMessage(notification, role);
  if (type === 'MISSION_PLANIFIEE') return phraseRendezVous(notification);
  if (type === 'MISSION_TERMINEE' && role === 'CLIENT') {
    return { phrase: p.termineeClient, detail: nom ? p.avisSur(nom) : pour };
  }
  return { phrase: AUTRES[type], detail: type === 'NOUVEL_AVIS' ? null : pour };
}

const AUTRES: Record<Notification['type'], string> = {
  NOUVELLE_DEMANDE: p.nouvelleDemande,
  NOUVELLE_OFFRE: p.offreSansDetail,
  NOUVEAU_MESSAGE: p.messageSansDetail,
  OFFRE_ACCEPTEE: p.acceptee,
  MISSION_PLANIFIEE: p.planifieeSansNom,
  MISSION_DEMARREE: p.demarree,
  MISSION_TERMINEE: p.terminee,
  MISSION_ANNULEE: p.annulee,
  NOUVEL_AVIS: p.avis,
};

const phraseOffre = ({ nom, prixCentimes }: Notification) =>
  nom && prixCentimes !== null ? p.offre(nom, formaterPrixCourt(prixCentimes)) : p.offreSansDetail;

function phraseMessage({ nom, extrait, titre }: Notification, role: Role): Phrase {
  const auteur = nom ? p.message(nom) : role === 'ARTISAN' && extrait ? p.messageDuClient : null;
  const detail = extrait ? t.citation(extrait) : titre ? t.pour(titre) : null;
  return { phrase: auteur ?? p.messageSansDetail, detail };
}

function phraseRendezVous({ nom, date, titre }: Notification): Phrase {
  const quand = date ? t.leJour(formaterJour(date), formaterHeure(date)) : null;
  return {
    phrase: nom ? p.planifiee(nom) : p.planifieeSansNom,
    detail: quand ?? (titre && t.pour(titre)),
  };
}
