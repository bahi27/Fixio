import { cleanup, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { oublierJetonCsrf } from '../api/client';
import { formaterPrix } from '../format';
import { fauxServeur, pageDe, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { textes } from '../textes';

const SESSION = 'GET /api/auth/session';
const CSRF: [number, unknown] = [200, { jetonCsrf: 'jeton' }];
const NON_LUES = 'GET /api/utilisateurs/moi/notifications/non-lues';
const CLIENT = '/api/clients/moi/missions/4';
const date = '2030-06-15T10:00:00Z';
const { paiement: t, paiementsAdmin: ta } = textes;
const connecte = (role: 'CLIENT' | 'ARTISAN' | 'ADMIN'): [number, unknown] => [
  200,
  { utilisateur: utilisateur(role) },
];
const fenetre = (nom: string) => within(screen.getByRole('dialog', { name: nom, hidden: true }));

beforeEach(oublierJetonCsrf);
afterEach(cleanup);

const mission = (statut: string) => ({
  mission: {
    id: 4,
    statut,
    prixFinalCentimes: 12000,
    ville: 'Lyon',
    datePlanifiee: date,
    dateDebut: null,
    dateFin: null,
    creeLe: date,
  },
  titreDemande: 'Fuite',
  adresse: null,
  artisanNomAffichage: 'Plomberie Haute',
  artisanTelephone: null,
});

const paiement = (statut: string, litige = false) => ({
  missionId: 4,
  statut,
  montantCentimes: 12000,
  litige,
  creeLe: date,
  payeLe: statut === 'EN_ATTENTE' ? null : date,
  clotureLe: null,
});

const suivi = (recu: unknown, enLigne = true, versement: string | null = null, actif = true) => ({
  enLigne,
  paiement: recu,
  versement,
  compteArtisanActif: actif,
});

const missionClient = (statut: string, etat: unknown) => ({
  [SESSION]: connecte('CLIENT'),
  [NON_LUES]: [200, { nombre: 0 }] as [number, unknown],
  'GET /api/csrf': CSRF,
  [`GET ${CLIENT}`]: [200, mission(statut)] as [number, unknown],
  [`GET ${CLIENT}/messages?page=0`]: [200, pageDe()] as [number, unknown],
  [`GET ${CLIENT}/avis`]: [200, { avis: null }] as [number, unknown],
  [`GET ${CLIENT}/paiement`]: [200, etat] as [number, unknown],
});

describe('paiement du client', () => {
  it('paie une mission planifiée ; en simulation, le paiement revient reçu', async () => {
    const appels = fauxServeur({
      ...missionClient('PLANIFIEE', suivi(null, true)),
      [`POST ${CLIENT}/paiement`]: [201, { url: `/missions/4?paiement=retour`, payee: true }],
    });
    ouvrirSite('/missions/4');
    fireEvent.click(await screen.findByRole('button', { name: t.payer(formaterPrix(12000)) }));
    expect(await screen.findByText(t.recu)).toBeTruthy();
    expect(appels.some((a) => a.methode === 'POST' && a.chemin === `${CLIENT}/paiement`)).toBe(
      true,
    );
  });

  it('confirme la fin d’une mission terminée et payée', async () => {
    const appels = fauxServeur({
      ...missionClient('TERMINEE', suivi(paiement('PAYE'), true)),
      [`POST ${CLIENT}/paiement/fin`]: [200, paiement('LIBERE')],
    });
    ouvrirSite('/missions/4');
    fireEvent.click(await screen.findByRole('button', { name: t.confirmer }));
    fireEvent.click(fenetre(t.confirmerTitre).getByRole('button', { name: t.confirmer }));
    await waitFor(() =>
      expect(appels.some((a) => a.chemin === `${CLIENT}/paiement/fin`)).toBe(true),
    );
  });

  it('en litige : ni confirmation, ni versement possible', async () => {
    fauxServeur(missionClient('TERMINEE', suivi(paiement('PAYE', true), true)));
    ouvrirSite('/missions/4');
    expect((await screen.findAllByText(t.litige)).length).toBeGreaterThan(0);
    expect(screen.queryByRole('button', { name: t.confirmer })).toBeNull();
  });

  it('au retour du prestataire, le serveur vérifie ; en attente, aucun bouton pour repayer', async () => {
    const appels = fauxServeur({
      ...missionClient('PLANIFIEE', suivi(paiement('EN_ATTENTE'), true)),
      [`POST ${CLIENT}/paiement/verification`]: [200, suivi(paiement('EN_ATTENTE'), true)],
    });
    ouvrirSite('/missions/4?paiement=retour');
    expect((await screen.findAllByText(t.attente)).length).toBeGreaterThan(0);
    expect(t.attente).toContain('Ne payez pas une seconde fois');
    expect(screen.queryByRole('button', { name: /Payer/ })).toBeNull();
    expect(appels.some((a) => a.chemin === `${CLIENT}/paiement/verification`)).toBe(true);
    expect(appels.some((a) => a.methode === 'GET' && a.chemin === `${CLIENT}/paiement`)).toBe(
      false,
    );
  });

  it('paiement en ligne désactivé et rien de payé : aucune section Paiement', async () => {
    fauxServeur(missionClient('PLANIFIEE', suivi(null, false)));
    ouvrirSite('/missions/4');
    expect(await screen.findByRole('complementary', { name: 'Rendez-vous' })).toBeTruthy();
    expect(screen.queryByRole('link', { name: t.titre })).toBeNull();
    expect(screen.queryByRole('button', { name: /Payer/ })).toBeNull();
  });
});

describe('paiements de l’artisan', () => {
  it('voit que le client n’a pas encore payé, sans bouton de paiement', async () => {
    fauxServeur({
      [SESSION]: connecte('ARTISAN'),
      [NON_LUES]: [200, { nombre: 0 }],
      'GET /api/artisans/moi/missions/4': [
        200,
        { ...mission('PLANIFIEE'), clientPrenom: 'Camille', clientTelephone: null },
      ],
      'GET /api/artisans/moi/missions/4/messages?page=0': [200, pageDe()],
      'GET /api/artisans/moi/missions/4/paiement': [200, suivi(null, true)],
    });
    ouvrirSite('/artisan/missions/4');
    expect(await screen.findByText(t.artisan.aPayer)).toBeTruthy();
    expect(screen.queryByRole('button', { name: /Payer/ })).toBeNull();
  });

  it('liste ses paiements avec un lien vers chaque mission', async () => {
    fauxServeur({
      [SESSION]: connecte('ARTISAN'),
      [NON_LUES]: [200, { nombre: 0 }],
      'GET /api/artisans/moi/paiements?page=0': [200, pageDe(paiement('LIBERE'))],
    });
    ouvrirSite('/artisan/paiements');
    const lien = await screen.findByRole('link', { name: t.mission(4) });
    expect(lien.getAttribute('href')).toBe('/artisan/missions/4');
    expect(screen.getByText(textes.statuts.LIBERE)).toBeTruthy();
  });
});

describe('paiements en administration', () => {
  const recu = {
    id: 9,
    missionId: 4,
    clientId: 2,
    profilArtisanId: 3,
    montantCentimes: 12000,
    statut: 'PAYE',
    sessionExterne: 'cs_test_1',
    paiementExterne: 'pi_test_1',
    creeLe: date,
    payeLe: date,
    litigeLe: date,
    clotureLe: null,
  };

  it('voit l’argent reçu en trop et relance un remboursement échoué', async () => {
    const enTrop = {
      id: 5,
      paiementId: 9,
      paiementExterne: 'pi_test_2',
      montantCentimes: 12000,
      devise: 'eur',
      motif: 'SECOND_PAIEMENT',
      statut: 'A_REMBOURSER',
      tentatives: 1,
      creeLe: date,
      rembourseLe: null,
    };
    const appels = fauxServeur({
      [SESSION]: connecte('ADMIN'),
      [NON_LUES]: [200, { nombre: 0 }],
      'GET /api/csrf': CSRF,
      'GET /api/admin/paiements?page=0': [200, pageDe(recu)],
      'GET /api/admin/paiements/en-trop?page=0': [200, pageDe(enTrop)],
      'POST /api/admin/paiements/en-trop/5/remboursement': [
        200,
        { ...enTrop, statut: 'REMBOURSE', tentatives: 2, rembourseLe: date },
      ],
    });
    ouvrirSite('/admin/paiements');
    expect(await screen.findByRole('heading', { name: ta.enTrop.titre })).toBeTruthy();
    expect(screen.getByText(new RegExp(ta.enTrop.motifs.SECOND_PAIEMENT))).toBeTruthy();
    fireEvent.click(screen.getByRole('button', { name: ta.enTrop.relancerNom(5) }));
    fireEvent.click(
      fenetre(ta.enTrop.relancerTitre(5)).getByRole('button', { name: ta.enTrop.relancer }),
    );
    expect(await screen.findByText(ta.enTrop.relance(5))).toBeTruthy();
    expect(appels.some((a) => a.chemin === '/api/admin/paiements/en-trop/5/remboursement')).toBe(
      true,
    );
  });

  it('tranche un litige en versant le paiement à l’artisan', async () => {
    const appels = fauxServeur({
      [SESSION]: connecte('ADMIN'),
      [NON_LUES]: [200, { nombre: 0 }],
      'GET /api/csrf': CSRF,
      'GET /api/admin/paiements/9': [200, recu],
      'GET /api/admin/audit?cible=PAIEMENT&cibleId=9&page=0': [200, pageDe()],
      'POST /api/admin/paiements/9/liberation': [200, { ...recu, statut: 'LIBERE' }],
    });
    ouvrirSite('/admin/paiements/9');
    expect(
      await screen.findByText('Versez l’argent à l’artisan ou remboursez le client'),
    ).toBeTruthy();
    fireEvent.click(screen.getByRole('button', { name: ta.libererNom(9) }));
    fireEvent.click(fenetre(ta.libererTitre(9)).getByRole('button', { name: ta.liberer }));
    expect(await screen.findByText(ta.libere(9))).toBeTruthy();
    expect(appels.some((a) => a.chemin === '/api/admin/paiements/9/liberation')).toBe(true);
  });
});
