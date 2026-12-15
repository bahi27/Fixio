import type { Mission, PaiementDeLaMission } from '../api/schemas';
import { formaterDate } from '../format';
import { textes } from '../textes';

const { suite, missions, paiement: argent } = textes;
const t = suite.mission;

/** Ce qu'il faut savoir d'une mission pour dire ce qui vient ensuite. */
export interface Situation {
  mission: Mission;
  /** Absent si le paiement n'a pas pu être lu. */
  suivi?: PaiementDeLaMission;
  /** La personne revient de la page de paiement : la confirmation arrive. */
  retour?: boolean;
  avisDonne?: boolean;
}

export type ActionClient = 'PAYER' | 'CONFIRMER' | 'ECRIRE' | 'NOTER' | 'NOUVELLE_DEMANDE';
export type ActionArtisan =
  | 'PLANIFIER'
  | 'COMMENCER'
  | 'TERMINER'
  | 'ECRIRE'
  | 'ACTIVER_VERSEMENTS'
  | 'VOIR_VERSEMENT'
  | 'VOIR_DEMANDES';

/** La phrase « Prochaine étape » et l'action principale qui va avec. */
type Suite<Action> = [etape: string, action: Action];

/** Tant que la mission n'est pas finie, chacun peut écrire à l'autre. */
export const missionOuverte = ({ statut }: Mission) =>
  statut === 'PLANIFIEE' || statut === 'EN_COURS';

const annulation = ({ motifAnnulation }: Mission) =>
  motifAnnulation ? missions.annuleeParAdministrateur(motifAnnulation) : t.annulee;

const resteAPayer = (suivi?: PaiementDeLaMission) =>
  Boolean(suivi?.enLigne && (!suivi.paiement || suivi.paiement.statut === 'EN_ATTENTE'));

export function suiteClient(situation: Situation): Suite<ActionClient> {
  const { mission, suivi } = situation;
  const terminee = mission.statut === 'TERMINEE';
  if (mission.statut === 'ANNULEE') return [annulation(mission), 'NOUVELLE_DEMANDE'];
  if (suivi?.paiement?.litige) return [argent.litige, terminee ? 'NOUVELLE_DEMANDE' : 'ECRIRE'];
  return terminee ? apresClient(situation) : pendantClient(situation);
}

function pendantClient({ mission, suivi, retour }: Situation): Suite<ActionClient> {
  if (resteAPayer(suivi)) {
    if (!suivi?.paiement) return [t.payer, 'PAYER'];
    return retour ? [argent.attente, 'ECRIRE'] : [t.payerEncore, 'PAYER'];
  }
  if (suivi?.paiement?.statut === 'REMBOURSE') return [t.rembourseClient, 'ECRIRE'];
  if (mission.statut === 'EN_COURS') return [t.enCoursClient, 'ECRIRE'];
  if (!mission.datePlanifiee) return [t.dateClient, 'ECRIRE'];
  return [t.attenteClient(formaterDate(mission.datePlanifiee)), 'ECRIRE'];
}

function apresClient({ suivi, avisDonne }: Situation): Suite<ActionClient> {
  if (suivi?.paiement?.statut === 'PAYE') return [t.confirmer, 'CONFIRMER'];
  return avisDonne ? [t.finie, 'NOUVELLE_DEMANDE'] : [t.noter, 'NOTER'];
}

export function suiteArtisan(situation: Situation): Suite<ActionArtisan> {
  const { mission, suivi } = situation;
  const terminee = mission.statut === 'TERMINEE';
  if (mission.statut === 'ANNULEE') return [annulation(mission), 'VOIR_DEMANDES'];
  if (suivi?.paiement?.litige) {
    return [argent.litige, terminee ? 'VOIR_DEMANDES' : pendantArtisan(situation)[1]];
  }
  return terminee ? apresArtisan(situation) : pendantArtisan(situation);
}

function pendantArtisan({ mission, suivi }: Situation): Suite<ActionArtisan> {
  const rembourse = suivi?.paiement?.statut === 'REMBOURSE';
  if (mission.statut === 'EN_COURS')
    return [rembourse ? t.rembourseArtisan : t.terminer, 'TERMINER'];
  if (rembourse) return [t.rembourseArtisan, 'ECRIRE'];
  if (!mission.datePlanifiee) return [t.dateArtisan, 'PLANIFIER'];
  const jour = formaterDate(mission.datePlanifiee);
  return resteAPayer(suivi) ? [t.impayee(jour), 'ECRIRE'] : [t.commencer(jour), 'COMMENCER'];
}

function apresArtisan({ suivi }: Situation): Suite<ActionArtisan> {
  if (suivi?.paiement?.statut === 'PAYE') return [t.attenteConfirmation, 'VOIR_DEMANDES'];
  if (!suivi?.versement) return [t.finie, 'VOIR_DEMANDES'];
  const enAttenteDuCompte = suivi.versement === 'EN_ATTENTE_COMPTE';
  return [
    argent.versementArtisan[suivi.versement],
    enAttenteDuCompte ? 'ACTIVER_VERSEMENTS' : 'VOIR_VERSEMENT',
  ];
}
