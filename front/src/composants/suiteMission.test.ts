import { describe, expect, it } from 'vitest';
import type { Mission, PaiementDeLaMission } from '../api/schemas';
import { textes } from '../textes';
import { suiteArtisan, suiteClient } from './suiteMission';

const date = '2030-12-10T10:00:00Z';
const t = textes.suite.mission;
type StatutPaiement = NonNullable<PaiementDeLaMission['paiement']>['statut'];

const mission = (statut: Mission['statut'], autres: Partial<Mission> = {}): Mission => ({
  id: 4,
  statut,
  prixFinalCentimes: 12000,
  ville: 'Lyon',
  datePlanifiee: date,
  dateDebut: null,
  dateFin: null,
  creeLe: date,
  ...autres,
});

const suivi = (
  statut: StatutPaiement | null,
  autres: Partial<PaiementDeLaMission> = {},
  litige = false,
): PaiementDeLaMission => ({
  enLigne: true,
  versement: null,
  compteArtisanActif: true,
  paiement: statut && {
    missionId: 4,
    statut,
    montantCentimes: 12000,
    litige,
    creeLe: date,
    payeLe: null,
    clotureLe: null,
  },
  ...autres,
});

const planifiee = mission('PLANIFIEE');
const enCours = mission('EN_COURS');
const terminee = mission('TERMINEE');
const annulee = mission('ANNULEE');
const sansDate = mission('PLANIFIEE', { datePlanifiee: null });
const horsLigne = suivi(null, { enLigne: false });

describe('prochaine étape du client', () => {
  it.each([
    ['paie d’abord la mission', { mission: planifiee, suivi: suivi(null) }, 'PAYER'],
    [
      'attend après un paiement',
      { mission: planifiee, suivi: suivi('EN_ATTENTE'), retour: true },
      'ECRIRE',
    ],
    ['reprend un paiement abandonné', { mission: planifiee, suivi: suivi('EN_ATTENTE') }, 'PAYER'],
    ['attend la date', { mission: sansDate, suivi: suivi('PAYE') }, 'ECRIRE'],
    ['attend l’intervention', { mission: planifiee, suivi: suivi('PAYE') }, 'ECRIRE'],
    ['attend la fin du travail', { mission: enCours, suivi: suivi('PAYE') }, 'ECRIRE'],
    ['confirme la fin', { mission: terminee, suivi: suivi('PAYE') }, 'CONFIRMER'],
    ['donne son avis', { mission: terminee, suivi: suivi('LIBERE') }, 'NOTER'],
    [
      'n’a plus rien à faire',
      { mission: terminee, suivi: suivi('LIBERE'), avisDonne: true },
      'NOUVELLE_DEMANDE',
    ],
    ['mission annulée', { mission: annulee, suivi: suivi(null) }, 'NOUVELLE_DEMANDE'],
    ['paiement illisible', { mission: planifiee }, 'ECRIRE'],
  ] as const)('%s', (_, situation, action) => expect(suiteClient(situation)[1]).toBe(action));

  it('en litige, ni paiement ni confirmation', () => {
    const contestee = suivi('PAYE', {}, true);
    expect(suiteClient({ mission: terminee, suivi: contestee })).toEqual([
      textes.paiement.litige,
      'NOUVELLE_DEMANDE',
    ]);
  });

  it('donne le motif d’une annulation par l’administration', () => {
    const [etape] = suiteClient({ mission: mission('ANNULEE', { motifAnnulation: 'Doublon' }) });
    expect(etape).toBe(textes.missions.annuleeParAdministrateur('Doublon'));
  });
});

describe('prochaine étape de l’artisan', () => {
  it.each([
    ['fixe la date', { mission: sansDate, suivi: suivi(null) }, 'PLANIFIER'],
    ['attend le paiement du client', { mission: planifiee, suivi: suivi(null) }, 'ECRIRE'],
    ['commence une mission payée', { mission: planifiee, suivi: suivi('PAYE') }, 'COMMENCER'],
    ['commence sans paiement en ligne', { mission: planifiee, suivi: horsLigne }, 'COMMENCER'],
    ['termine', { mission: enCours, suivi: suivi('PAYE') }, 'TERMINER'],
    ['attend la confirmation', { mission: terminee, suivi: suivi('PAYE') }, 'VOIR_DEMANDES'],
    [
      'active ses versements',
      { mission: terminee, suivi: suivi('LIBERE', { versement: 'EN_ATTENTE_COMPTE' }) },
      'ACTIVER_VERSEMENTS',
    ],
    [
      'suit son versement',
      { mission: terminee, suivi: suivi('LIBERE', { versement: 'EFFECTUE' }) },
      'VOIR_VERSEMENT',
    ],
    ['mission annulée', { mission: annulee, suivi: horsLigne }, 'VOIR_DEMANDES'],
  ] as const)('%s', (_, situation, action) => expect(suiteArtisan(situation)[1]).toBe(action));

  it('client remboursé : il se met d’accord avant de commencer, mais peut finir un travail en cours', () => {
    const rembourse = suivi('REMBOURSE');
    expect(suiteArtisan({ mission: planifiee, suivi: rembourse })).toEqual([
      t.rembourseArtisan,
      'ECRIRE',
    ]);
    expect(suiteArtisan({ mission: enCours, suivi: rembourse })[1]).toBe('TERMINER');
  });

  it('un litige se règle à part : le travail en cours peut toujours être terminé', () =>
    expect(suiteArtisan({ mission: enCours, suivi: suivi('PAYE', {}, true) })).toEqual([
      textes.paiement.litige,
      'TERMINER',
    ]));
});
