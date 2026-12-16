import { describe, expect, it } from 'vitest';
import type { Demande, Mission, PaiementAdmin, PaiementDeLaMission } from '../api/schemas';
import { textes } from '../textes';
import {
  ARTISAN_ADMIN,
  COMPTE_ADMIN,
  DEMANDE_ARTISAN,
  OFFRE_ARTISAN,
  OFFRE_CLIENT,
  RIEN_A_FAIRE as RIEN,
  VERSEMENT_ARTISAN,
  etapeDemandeClient,
  etapeMissionArtisan,
  etapeMissionClient,
  etapePaiementAdmin,
} from './prochaineEtape';
import type { Etape } from './prochaineEtape';

const date = '2030-12-10T10:00:00Z';

/** Ce que fait le bouton : une action, une adresse, ou aucun bouton. */
function bouton({ bouton: b }: Etape<string>): string | null {
  if (!b) return null;
  return 'vers' in b ? b.vers : b.action;
}

const verifier = (etape: Etape<string>, titre: string, attendu: string | null) => {
  expect([etape.titre, bouton(etape)]).toEqual([titre, attendu]);
  expect(etape.explication).toMatch(/\S.*\.$/);
};

describe('statuts qui suffisent à décider', () => {
  const tables = {
    'artisan, demande': DEMANDE_ARTISAN,
    'client, offre': OFFRE_CLIENT,
    'artisan, offre': OFFRE_ARTISAN,
    'artisan, argent': VERSEMENT_ARTISAN,
    'administration, artisan': ARTISAN_ADMIN,
    'administration, compte': COMPTE_ADMIN,
  };

  it.each([
    ['artisan, demande', 'BROUILLON', RIEN, null],
    ['artisan, demande', 'PUBLIEE', 'Proposez votre prix', 'PROPOSER'],
    ['artisan, demande', 'ATTRIBUEE', 'Vérifiez vos missions', '/artisan/missions'],
    ['artisan, demande', 'TERMINEE', RIEN, null],
    ['artisan, demande', 'ANNULEE', RIEN, null],
    ['client, offre', 'EN_ATTENTE', 'Acceptez cette offre si elle vous convient', 'ACCEPTER'],
    ['client, offre', 'ACCEPTEE', 'Suivez votre mission', '/missions'],
    ['client, offre', 'REFUSEE', RIEN, null],
    ['client, offre', 'RETIREE', RIEN, null],
    ['client, offre', 'EXPIREE', RIEN, null],
    ['artisan, offre', 'EN_ATTENTE', RIEN, null],
    ['artisan, offre', 'ACCEPTEE', 'Préparez votre mission', '/artisan/missions'],
    ['artisan, offre', 'REFUSEE', RIEN, null],
    ['artisan, offre', 'RETIREE', RIEN, null],
    ['artisan, offre', 'EXPIREE', RIEN, null],
    [
      'artisan, argent',
      'EN_ATTENTE_COMPTE',
      'Activez la réception de vos paiements',
      '/artisan/versements',
    ],
    ['artisan, argent', 'EN_COURS', RIEN, null],
    ['artisan, argent', 'A_RELANCER', RIEN, null],
    ['artisan, argent', 'EFFECTUE', RIEN, null],
    ['artisan, argent', 'ANNULE', RIEN, null],
    ['administration, artisan', 'EN_ATTENTE', 'Approuvez ou refusez ce profil', 'APPROUVER'],
    ['administration, artisan', 'VERIFIE', RIEN, null],
    ['administration, artisan', 'REFUSE', RIEN, null],
    ['administration, compte', 'ACTIF', RIEN, null],
    [
      'administration, compte',
      'SUSPENDU',
      'Réactivez ce compte si le problème est réglé',
      'REACTIVER',
    ],
    ['administration, compte', 'DESACTIVE', RIEN, null],
  ] as const)('%s %s : %s', (table, statut, titre, attendu) => {
    const etape = (tables[table] as Record<string, Etape<string>>)[statut];
    if (!etape) throw new Error(`Statut absent : ${statut}`);
    verifier(etape, titre, attendu);
  });
});

describe('demande du client', () => {
  const demande = (statut: Demande['statut'], masquee = false) => ({ statut, masquee }) as Demande;

  it.each([
    ['BROUILLON', false, 'Publiez votre demande', 'PUBLIER'],
    ['PUBLIEE', false, RIEN, null],
    ['PUBLIEE', true, 'Choisissez une offre', '#offres'],
    ['ATTRIBUEE', true, 'Suivez votre mission', '/missions'],
    ['TERMINEE', true, RIEN, null],
    ['ANNULEE', false, RIEN, null],
  ] as const)('%s, offre à lire : %s', (statut, offre, titre, attendu) =>
    verifier(etapeDemandeClient(demande(statut), offre), titre, attendu),
  );

  it('masquée par notre équipe, elle le dit avant tout le reste', () => {
    const etape = etapeDemandeClient(demande('PUBLIEE', true), true);
    expect(etape.titre).toBe(RIEN);
    expect(etape.explication).toContain('masqué');
  });
});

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

type StatutPaiement = NonNullable<PaiementDeLaMission['paiement']>['statut'];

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

describe('mission du client', () => {
  const REPRENDRE = 'Reprenez votre paiement';
  const suiteRemboursement = 'Décidez de la suite avec l’artisan';

  it.each([
    ['à payer', { mission: planifiee, suivi: suivi(null) }, 'Payez la mission', 'PAYER'],
    [
      'vient de payer',
      { mission: planifiee, suivi: suivi('EN_ATTENTE'), retour: true },
      RIEN,
      null,
    ],
    ['a abandonné', { mission: planifiee, suivi: suivi('EN_ATTENTE') }, REPRENDRE, 'PAYER'],
    [
      'sans date',
      { mission: sansDate, suivi: suivi('PAYE') },
      'Convenez d’une date avec l’artisan',
      '#messages',
    ],
    ['payée, à venir', { mission: planifiee, suivi: suivi('PAYE') }, RIEN, null],
    ['fin confirmée par erreur', { mission: planifiee, suivi: suivi('LIBERE') }, RIEN, null],
    [
      'remboursée',
      { mission: planifiee, suivi: suivi('REMBOURSE') },
      suiteRemboursement,
      '#messages',
    ],
    ['en cours', { mission: enCours, suivi: suivi('PAYE') }, RIEN, null],
    [
      'terminée, payée',
      { mission: terminee, suivi: suivi('PAYE') },
      'Confirmez la fin de la mission',
      'CONFIRMER',
    ],
    ['fin confirmée', { mission: terminee, suivi: suivi('LIBERE') }, 'Donnez votre avis', '#avis'],
    ['avis donné', { mission: terminee, suivi: suivi('LIBERE'), avisDonne: true }, RIEN, null],
    ['annulée', { mission: annulee, suivi: suivi(null) }, RIEN, null],
    ['paiement illisible', { mission: planifiee }, RIEN, null],
  ] as const)('%s', (_, situation, titre, attendu) =>
    verifier(etapeMissionClient(situation), titre, attendu),
  );

  it('contestée : ni paiement ni confirmation', () =>
    expect(etapeMissionClient({ mission: terminee, suivi: suivi('PAYE', {}, true) })).toEqual({
      titre: RIEN,
      explication: textes.paiement.litige,
    }));

  it('annulée par l’administration : le motif est donné', () => {
    const mot = mission('ANNULEE', { motifAnnulation: 'Doublon' });
    expect(etapeMissionClient({ mission: mot }).explication).toContain('Doublon');
  });
});

describe('mission de l’artisan', () => {
  const COMMENCER = 'Commencez l’intervention une fois sur place';
  const TERMINER = 'Terminez l’intervention quand le travail est fini';
  const avecVersement = (versement: PaiementDeLaMission['versement']) =>
    suivi('LIBERE', { versement });

  it.each([
    [
      'sans date',
      { mission: sansDate, suivi: suivi(null) },
      'Fixez la date d’intervention',
      'PLANIFIER',
    ],
    ['pas encore payée', { mission: planifiee, suivi: suivi(null) }, RIEN, null],
    ['payée', { mission: planifiee, suivi: suivi('PAYE') }, COMMENCER, 'COMMENCER'],
    ['sans paiement en ligne', { mission: planifiee, suivi: horsLigne }, COMMENCER, 'COMMENCER'],
    [
      'remboursée',
      { mission: planifiee, suivi: suivi('REMBOURSE') },
      'Écrivez au client avant de commencer',
      '#messages',
    ],
    ['en cours', { mission: enCours, suivi: suivi('PAYE') }, TERMINER, 'TERMINER'],
    ['en cours, remboursée', { mission: enCours, suivi: suivi('REMBOURSE') }, TERMINER, 'TERMINER'],
    ['terminée, à confirmer', { mission: terminee, suivi: suivi('PAYE') }, RIEN, null],
    [
      'compte à activer',
      { mission: terminee, suivi: avecVersement('EN_ATTENTE_COMPTE') },
      'Activez la réception de vos paiements',
      '/artisan/versements',
    ],
    ['argent reçu', { mission: terminee, suivi: avecVersement('EFFECTUE') }, RIEN, null],
    ['terminée sans paiement en ligne', { mission: terminee, suivi: horsLigne }, RIEN, null],
    ['annulée', { mission: annulee, suivi: horsLigne }, RIEN, null],
  ] as const)('%s', (_, situation, titre, attendu) =>
    verifier(etapeMissionArtisan(situation), titre, attendu),
  );

  it('une contestation se règle à part : le travail en cours peut toujours être terminé', () => {
    const conteste = suivi('PAYE', {}, true);
    const etape = etapeMissionArtisan({ mission: enCours, suivi: conteste });
    expect([bouton(etape), etape.explication]).toEqual(['TERMINER', textes.paiement.litige]);
    expect(bouton(etapeMissionArtisan({ mission: terminee, suivi: conteste }))).toBeNull();
  });
});

describe('paiement en administration', () => {
  const paiement = (statut: PaiementAdmin['statut'], litigeLe: string | null = null) =>
    ({ statut, litigeLe }) as PaiementAdmin;

  it.each(['EN_ATTENTE', 'PAYE', 'LIBERE', 'REMBOURSE'] as const)('%s : rien à décider', (statut) =>
    verifier(etapePaiementAdmin(paiement(statut)), RIEN, null),
  );

  it('contesté et pas encore réglé : il faut décider', () => {
    expect(bouton(etapePaiementAdmin(paiement('PAYE', date)))).toBe('VERSER');
    expect(bouton(etapePaiementAdmin(paiement('REMBOURSE', date)))).toBeNull();
  });
});
