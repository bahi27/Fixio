import { cleanup, fireEvent, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { oublierJetonCsrf } from '../api/client';
import { fauxServeur, pageDe, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { textes } from '../textes';

const CLIENT = '/api/clients/moi/missions/4';
const ARTISAN = '/api/artisans/moi/missions/4';
const date = '2030-06-15T10:00:00Z';
const { paiementDirect: t } = textes;
const SANS_PAIEMENT_EN_LIGNE = {
  enLigne: false,
  paiement: null,
  versement: null,
  compteArtisanActif: false,
};

beforeEach(oublierJetonCsrf);
afterEach(cleanup);

const mission = (statut: string, paiementEnvoyeLe: string | null = null) => ({
  id: 4,
  statut,
  prixFinalCentimes: 12000,
  ville: 'Lyon',
  datePlanifiee: date,
  dateDebut: null,
  dateFin: null,
  creeLe: date,
  paiementEnvoyeLe,
  paiementRecuLe: null,
});

const page = (racine: string, role: 'CLIENT' | 'ARTISAN', detail: unknown) => ({
  'GET /api/auth/session': [200, { utilisateur: utilisateur(role) }] as [number, unknown],
  'GET /api/utilisateurs/moi/notifications/non-lues': [200, { nombre: 0 }] as [number, unknown],
  'GET /api/csrf': [200, { jetonCsrf: 'jeton' }] as [number, unknown],
  [`GET ${racine}`]: [200, detail] as [number, unknown],
  [`GET ${racine}/messages?page=0`]: [200, pageDe()] as [number, unknown],
  [`GET ${racine}/avis`]: [200, { avis: null }] as [number, unknown],
  [`GET ${racine}/paiement`]: [200, SANS_PAIEMENT_EN_LIGNE] as [number, unknown],
});

const detailClient = (statut: string, envoye: string | null = null) => ({
  mission: mission(statut, envoye),
  titreDemande: 'Fuite',
  adresse: null,
  artisanNomAffichage: 'Plomberie Haute',
  artisanTelephone: null,
  moyensPaiement: ['VIREMENT', 'CHEQUE'],
});

describe('paiement direct', () => {
  it('le client voit comment payer l’artisan, sans paiement en ligne', async () => {
    fauxServeur(page(CLIENT, 'CLIENT', detailClient('PLANIFIEE')));
    ouvrirSite('/missions/4');
    expect(await screen.findByText('Virement, Chèque')).toBeTruthy();
    expect(screen.getByText(t.consigne)).toBeTruthy();
    expect(screen.queryByRole('button', { name: t.jaiPaye })).toBeNull();
  });

  it('une fois la mission terminée, le client déclare avoir payé', async () => {
    const appels = fauxServeur({
      ...page(CLIENT, 'CLIENT', detailClient('TERMINEE')),
      [`PUT ${CLIENT}/paiement-envoye`]: [200, mission('TERMINEE', date)],
    });
    ouvrirSite('/missions/4');
    fireEvent.click(await screen.findByRole('button', { name: t.jaiPaye }));
    await waitFor(() => expect(appels.some(({ methode }) => methode === 'PUT')).toBe(true));
  });

  it('le client peut annuler sa déclaration', async () => {
    fauxServeur(page(CLIENT, 'CLIENT', detailClient('TERMINEE', date)));
    ouvrirSite('/missions/4');
    expect(await screen.findByRole('button', { name: t.annuler })).toBeTruthy();
  });

  it('l’artisan déclare le paiement reçu', async () => {
    const detail = {
      mission: mission('TERMINEE', date),
      titreDemande: 'Fuite',
      adresse: null,
      clientPrenom: null,
      clientTelephone: null,
    };
    fauxServeur(page(ARTISAN, 'ARTISAN', detail));
    ouvrirSite('/artisan/missions/4');
    expect(await screen.findByText(t.clientAPaye)).toBeTruthy();
    expect(screen.getByRole('button', { name: t.recu })).toBeTruthy();
  });
});
