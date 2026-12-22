import type {
  ArtisanAVerifier,
  Compte,
  Demande,
  DemandeArtisan,
  Mission,
  OffreRecue,
  PaiementAdmin,
  PaiementDeLaMission,
  Versement,
} from '../api/schemas';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';

/**
 * La boîte « Prochaine étape » de chaque page de détail, selon le rôle et le statut : tout est ici.
 * Un nouveau statut sans sa ligne ne compile pas.
 */

const { paiement: argent, missions } = textes;

/** Un bouton mène à une autre page ou section, ou lance une action que la page sait faire. */
type Bouton<Action> = { libelle: string; vers: string } | { libelle: string; action: Action };

export interface Etape<Action extends string = never> {
  titre: string;
  explication: string;
  bouton?: Bouton<Action>;
}

export const RIEN_A_FAIRE = 'Rien à faire pour l’instant';
const rien = (explication: string): Etape => ({ titre: RIEN_A_FAIRE, explication });

const VOIR_MISSIONS = 'Voir mes missions';
const ecrireA = (qui: string) => ({ libelle: `Écrire ${qui}`, vers: '#messages' });

/* Client : sa demande */

type EtapeDemande = Etape<'PUBLIER'>;

const SUIVRE_MISSION: Etape = {
  titre: 'Suivez votre mission',
  explication: 'Vous avez choisi un artisan. La suite se passe dans vos missions.',
  bouton: { libelle: VOIR_MISSIONS, vers: '/missions' },
};

const CHOISIR_OFFRE: Etape = {
  titre: 'Choisissez une offre',
  explication: 'Comparez les prix et les délais, puis ouvrez l’offre qui vous convient.',
  bouton: { libelle: 'Voir les offres', vers: '#offres' },
};

const DEMANDE_CLIENT: Record<Demande['statut'], EtapeDemande> = {
  BROUILLON: {
    titre: 'Publiez votre demande',
    explication: 'Les artisans ne la voient pas encore. Publiez-la pour recevoir des offres.',
    bouton: { libelle: textes.demandes.publier, action: 'PUBLIER' },
  },
  PUBLIEE: rien('Les artisans voient votre demande. Vous serez prévenu dès la première offre.'),
  ATTRIBUEE: SUIVRE_MISSION,
  TERMINEE: rien('Les travaux sont terminés.'),
  ANNULEE: rien('Cette demande est annulée. Vous pouvez en déposer une autre.'),
};

export function etapeDemandeClient(demande: Demande, offreEnAttente: boolean): EtapeDemande {
  if (demande.masquee) {
    return rien('Notre équipe a masqué cette demande : les artisans ne la voient plus.');
  }
  if (demande.statut === 'PUBLIEE' && offreEnAttente) return CHOISIR_OFFRE;
  return DEMANDE_CLIENT[demande.statut];
}

/* Artisan : la demande d'un client */

const DEMANDE_FERMEE = rien('Cette demande ne reçoit plus d’offre.');

export const DEMANDE_ARTISAN: Record<DemandeArtisan['statut'], Etape<'PROPOSER'>> = {
  BROUILLON: DEMANDE_FERMEE,
  PUBLIEE: {
    titre: 'Proposez votre prix',
    explication: 'Le client verra votre offre tout de suite.',
    bouton: { libelle: textes.artisan.offreTitre, action: 'PROPOSER' },
  },
  ATTRIBUEE: {
    titre: 'Vérifiez vos missions',
    explication: 'Le client a choisi un artisan. Si c’est vous, la suite est dans vos missions.',
    bouton: { libelle: VOIR_MISSIONS, vers: '/artisan/missions' },
  },
  TERMINEE: DEMANDE_FERMEE,
  ANNULEE: DEMANDE_FERMEE,
};

/* Une offre, vue par le client puis par l'artisan */

export const OFFRE_CLIENT: Record<OffreRecue['statut'], Etape<'ACCEPTER'>> = {
  EN_ATTENTE: {
    titre: 'Acceptez cette offre si elle vous convient',
    explication: 'Les autres offres seront alors refusées.',
    bouton: { libelle: textes.offresRecues.accepter, action: 'ACCEPTER' },
  },
  ACCEPTEE: SUIVRE_MISSION,
  REFUSEE: rien('Cette offre n’a pas été retenue.'),
  RETIREE: rien('L’artisan a retiré cette offre.'),
  EXPIREE: rien('Cette offre n’est plus valable : sa date limite est passée.'),
};

export const OFFRE_ARTISAN: Record<OffreRecue['statut'], Etape> = {
  EN_ATTENTE: rien('Le client n’a pas encore répondu. Vous serez prévenu s’il accepte.'),
  ACCEPTEE: {
    titre: 'Préparez votre mission',
    explication: 'Le client a accepté votre offre. La suite se passe dans vos missions.',
    bouton: { libelle: VOIR_MISSIONS, vers: '/artisan/missions' },
  },
  REFUSEE: rien('Le client a choisi une autre offre ou annulé sa demande.'),
  RETIREE: rien('Vous avez retiré cette offre.'),
  EXPIREE: rien('Votre offre a dépassé sa date limite.'),
};

/* Une mission : le paiement, la date et l'avis comptent autant que le statut */

export interface Situation {
  mission: Mission;
  /** Absent si le paiement n'a pas pu être lu. */
  suivi?: PaiementDeLaMission;
  /** La personne revient de la page de paiement : la confirmation arrive. */
  retour?: boolean;
  avisDonne?: boolean;
}

/** Tant que la mission n'est pas finie, chacun peut écrire à l'autre. */
export const missionOuverte = ({ statut }: Mission) =>
  statut === 'PLANIFIEE' || statut === 'EN_COURS';

const annulee = ({ motifAnnulation }: Mission) =>
  rien(
    motifAnnulation
      ? missions.annuleeParAdministrateur(motifAnnulation)
      : 'Cette mission est annulée.',
  );

const resteAPayer = (suivi?: PaiementDeLaMission) =>
  Boolean(suivi?.enLigne && (!suivi.paiement || suivi.paiement.statut === 'EN_ATTENTE'));

type EtapeMissionClient = Etape<'PAYER' | 'CONFIRMER'>;

export function etapeMissionClient(situation: Situation): EtapeMissionClient {
  const { mission, suivi } = situation;
  if (mission.statut === 'ANNULEE') return annulee(mission);
  if (suivi?.paiement?.litige) return rien(argent.litige);
  return mission.statut === 'TERMINEE' ? apresClient(situation) : pendantClient(situation);
}

function pendantClient(situation: Situation): EtapeMissionClient {
  const { mission, suivi } = situation;
  if (resteAPayer(suivi)) return etapePaiement(situation);
  if (suivi?.paiement?.statut === 'REMBOURSE') {
    return {
      titre: 'Décidez de la suite avec l’artisan',
      explication: 'Votre paiement a été remboursé.',
      bouton: ecrireA('à l’artisan'),
    };
  }
  if (mission.statut === 'EN_COURS') return rien('L’artisan a commencé l’intervention.');
  if (mission.datePlanifiee) {
    return rien(`L’artisan intervient le ${formaterDate(mission.datePlanifiee)}.`);
  }
  return {
    titre: 'Convenez d’une date avec l’artisan',
    explication: 'Il l’enregistrera ensuite, et vous serez prévenu.',
    bouton: ecrireA('à l’artisan'),
  };
}

function etapePaiement({ mission, suivi, retour }: Situation): EtapeMissionClient {
  const commence = Boolean(suivi?.paiement);
  if (commence && retour) return rien(argent.attente);
  return {
    titre: commence ? 'Reprenez votre paiement' : 'Payez la mission',
    explication: commence
      ? 'Il n’est pas encore reçu. Si vous venez de payer, attendez une minute.'
      : 'L’artisan commence après votre paiement.',
    bouton: { libelle: argent.payer(formaterPrix(mission.prixFinalCentimes)), action: 'PAYER' },
  };
}

function apresClient({ suivi, avisDonne }: Situation): EtapeMissionClient {
  if (suivi?.paiement?.statut === 'PAYE') {
    return {
      titre: 'Confirmez la fin de la mission',
      explication: 'Vérifiez d’abord le travail : l’artisan sera payé ensuite.',
      bouton: { libelle: argent.confirmer, action: 'CONFIRMER' },
    };
  }
  if (avisDonne) return rien('La mission est terminée. Merci pour votre avis.');
  return {
    titre: 'Donnez votre avis',
    explication: 'La mission est terminée. Votre avis aide les autres clients à choisir.',
    bouton: { libelle: 'Donner mon avis', vers: '#avis' },
  };
}

type EtapeMissionArtisan = Etape<'PLANIFIER' | 'COMMENCER' | 'TERMINER'>;

export function etapeMissionArtisan(situation: Situation): EtapeMissionArtisan {
  const { mission, suivi } = situation;
  const terminee = mission.statut === 'TERMINEE';
  if (mission.statut === 'ANNULEE') return annulee(mission);
  if (suivi?.paiement?.litige) {
    // Le désaccord se règle à part : un travail en cours peut toujours être terminé.
    return terminee
      ? rien(argent.litige)
      : { ...pendantArtisan(situation), explication: argent.litige };
  }
  return terminee ? apresArtisan(suivi) : pendantArtisan(situation);
}

const FIXER_DATE: EtapeMissionArtisan = {
  titre: 'Fixez la date d’intervention',
  explication: 'Convenez-en d’abord avec le client par message. Il sera prévenu.',
  bouton: { libelle: missions.planifier, action: 'PLANIFIER' },
};

const ECRIRE_AU_CLIENT: EtapeMissionArtisan = {
  titre: 'Écrivez au client avant de commencer',
  explication: 'Son paiement lui a été remboursé.',
  bouton: ecrireA('au client'),
};

function pendantArtisan({ mission, suivi }: Situation): EtapeMissionArtisan {
  const rembourse = suivi?.paiement?.statut === 'REMBOURSE';
  if (mission.statut === 'EN_COURS') return terminer(rembourse);
  if (rembourse) return ECRIRE_AU_CLIENT;
  if (!mission.datePlanifiee) return FIXER_DATE;
  const jour = formaterDate(mission.datePlanifiee);
  if (resteAPayer(suivi)) {
    return rien(`Intervention prévue le ${jour}. Vous commencerez quand le client aura payé.`);
  }
  return {
    titre: 'Commencez l’intervention une fois sur place',
    explication: `Elle est prévue le ${jour}.`,
    bouton: { libelle: missions.demarrer, action: 'COMMENCER' },
  };
}

const terminer = (rembourse: boolean): EtapeMissionArtisan => ({
  titre: 'Terminez l’intervention quand le travail est fini',
  explication: rembourse
    ? 'Le client a été remboursé : écrivez-lui avant de poursuivre.'
    : 'Le client pourra ensuite confirmer la fin.',
  bouton: { libelle: missions.terminer, action: 'TERMINER' },
});

function apresArtisan(suivi?: PaiementDeLaMission): Etape {
  if (suivi?.paiement?.statut === 'PAYE') {
    return rien('Le client doit confirmer la fin de la mission. Vous serez payé ensuite.');
  }
  if (suivi?.versement) return VERSEMENT_ARTISAN[suivi.versement];
  return rien('La mission est terminée.');
}

/* Artisan : l'argent d'une mission */

export const VERSEMENT_ARTISAN: Record<Versement['statut'], Etape> = {
  EN_ATTENTE_COMPTE: {
    titre: 'Activez la réception de vos paiements',
    explication: 'L’argent de cette mission vous attend.',
    bouton: { libelle: argent.activerCompte, vers: '/artisan/versements' },
  },
  EN_COURS: rien(argent.versementArtisan.EN_COURS),
  A_RELANCER: rien(argent.versementArtisan.A_RELANCER),
  EFFECTUE: rien(argent.versementArtisan.EFFECTUE),
  ANNULE: rien(argent.versementArtisan.ANNULE),
};

/* Administration */

export const ARTISAN_ADMIN: Record<ArtisanAVerifier['statutVerification'], Etape<'APPROUVER'>> = {
  EN_ATTENTE: {
    titre: 'Approuvez ou refusez ce profil',
    explication: 'Contrôlez d’abord le SIRET et les documents.',
    bouton: { libelle: textes.admin.approuver, action: 'APPROUVER' },
  },
  VERIFIE: rien('Ce profil est vérifié : l’artisan peut proposer des offres.'),
  REFUSE: rien('Ce profil est refusé. L’artisan peut corriger son dossier.'),
};

export const COMPTE_ADMIN: Record<Compte['statut'], Etape<'REACTIVER'>> = {
  ACTIF: rien('Ce compte fonctionne normalement.'),
  SUSPENDU: {
    titre: 'Réactivez ce compte si le problème est réglé',
    explication: 'Pour l’instant, il ne peut plus se connecter.',
    bouton: { libelle: textes.comptes.reactiver, action: 'REACTIVER' },
  },
  DESACTIVE: rien('Ce compte est fermé.'),
};

type EtapePaiementAdmin = Etape<'VERSER'>;

const PAIEMENT_ADMIN: Record<PaiementAdmin['statut'], EtapePaiementAdmin> = {
  EN_ATTENTE: rien('Le client n’a pas terminé son paiement.'),
  PAYE: rien('Le client confirmera la fin de la mission. En cas de désaccord, décidez ci-dessous.'),
  LIBERE: rien('L’argent revient à l’artisan. Un remboursement reste possible avant le versement.'),
  REMBOURSE: rien('Le client est remboursé.'),
};

const PAIEMENT_CONTESTE: EtapePaiementAdmin = {
  titre: 'Versez l’argent à l’artisan ou remboursez le client',
  explication: 'Le client conteste ce paiement auprès de sa banque.',
  bouton: { libelle: textes.paiementsAdmin.liberer, action: 'VERSER' },
};

export const etapePaiementAdmin = ({ statut, litigeLe }: PaiementAdmin): EtapePaiementAdmin =>
  litigeLe && statut === 'PAYE' ? PAIEMENT_CONTESTE : PAIEMENT_ADMIN[statut];
