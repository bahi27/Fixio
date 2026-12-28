import type { DemandeAccueil } from '../api/schemas';
import { formaterJourRelatif } from '../format';
import { textes } from '../textes';
import type { Ton } from './Statut';

const { etats, deposee, avec } = textes.accueil.connecte;

/** Où en est une demande, en une pastille : d'abord la mission, puis les offres, puis la demande. */
export function etatDemande({ mission, offresEnAttente, statut }: DemandeAccueil): {
  texte: string;
  ton: Ton;
} {
  if (mission) return etatMission(mission);
  if (offresEnAttente > 0) return { texte: etats.reponses(offresEnAttente), ton: 'actif' };
  if (statut === 'PUBLIEE') return { texte: etats.attente, ton: 'attente' };
  if (statut === 'BROUILLON') return { texte: etats.brouillon, ton: 'neutre' };
  return { texte: textes.statuts[statut], ton: 'neutre' };
}

function etatMission(mission: NonNullable<DemandeAccueil['mission']>): { texte: string; ton: Ton } {
  switch (mission.statut) {
    case 'PLANIFIEE':
      return mission.datePlanifiee
        ? { texte: etats.rendezVous, ton: 'positif' }
        : { texte: etats.choisi, ton: 'positif' };
    case 'EN_COURS':
      return { texte: etats.enCours, ton: 'actif' };
    case 'TERMINEE':
      return { texte: etats.terminee, ton: 'neutre' };
    case 'ANNULEE':
      return { texte: etats.annulee, ton: 'neutre' };
  }
}

/** Sous le titre : avec qui, sinon depuis quand. */
export const sousTitreDemande = ({ mission, creeLe }: DemandeAccueil) =>
  mission?.artisanNomAffichage
    ? avec(mission.artisanNomAffichage)
    : deposee(formaterJourRelatif(creeLe));

/** Une demande devenue mission s'ouvre sur la mission ; sinon sur la demande et ses offres. */
export const lienDemande = ({ id, mission }: DemandeAccueil) =>
  mission ? `/missions/${mission.id}` : `/demandes/${id}`;
