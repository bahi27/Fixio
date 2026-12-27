import { cleanup, fireEvent, screen, within } from '@testing-library/react';
import { afterEach, expect, test } from 'vitest';
import { fauxServeur, pageDe, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { textes } from '../textes';

const t = textes.offresRecues;
const DEMANDE = {
  id: 1,
  specialiteId: 11,
  precisionMetier: null,
  codePostal: '69003',
  ville: 'Lyon',
  titre: 'Fuite sous l’évier',
  description: 'L’eau coule.',
  budgetMinCentimes: null,
  budgetMaxCentimes: null,
  urgence: 'NORMALE',
  dateInterventionSouhaitee: '2027-01-06T00:00:00Z',
  statut: 'PUBLIEE',
  creeLe: '2026-12-20T10:00:00Z',
};

const offre = (id: number, nom: string, prix: number, note = 0, avis = 0) => ({
  id,
  prixProposeCentimes: prix,
  description: null,
  dureeEstimeeHeures: 2,
  dateExpiration: '2027-01-20T00:00:00Z',
  statut: 'EN_ATTENTE',
  creeLe: '2026-12-21T10:00:00Z',
  artisan: {
    nomAffichage: nom,
    noteMoyenne: note,
    nombreAvis: avis,
    tarifHoraireIndicatifCentimes: null,
    villeIntervention: 'Lyon',
    moyensPaiement: ['VIREMENT'],
  },
});

afterEach(cleanup);

const carte = (nom: string): HTMLElement => {
  const bouton = screen.getByRole('button', { name: `Choisir ${nom}` });
  const element = bouton.closest('li');
  if (!element) throw new Error(`Pas de carte pour ${nom}`);
  return element;
};

function ouvrirOffres(...offres: object[]) {
  fauxServeur({
    'GET /api/auth/session': [200, { utilisateur: utilisateur('CLIENT') }],
    'GET /api/clients/moi/demandes/1': [200, DEMANDE],
    'GET /api/clients/moi/demandes/1/offres?page=0': [200, pageDe(...offres)],
    'GET /api/clients/moi/demandes/1/photos': [200, []],
    'GET /api/categories?page=0&taille=50': [200, pageDe({ id: 1, nom: 'Plomberie' })],
    'GET /api/specialites?page=0&taille=50': [
      200,
      pageDe({ id: 11, categorieId: 1, nom: 'Plomberie', generale: true }),
    ],
  });
  ouvrirSite('/demandes/1');
}

test('le moins cher et le mieux noté sont signalés quand deux offres se distinguent', async () => {
  ouvrirOffres(offre(1, 'Benali Plomberie', 12000), offre(2, 'Girard Dépannage', 14000, 4.8, 3));
  await screen.findByRole('heading', { name: t.reponses(2) });
  expect(within(carte('Benali Plomberie')).getByText(t.moinsCher)).toBeTruthy();
  expect(within(carte('Girard Dépannage')).getByText(t.mieuxNote)).toBeTruthy();
});

test('une seule offre ne reçoit aucune distinction', async () => {
  ouvrirOffres(offre(1, 'Benali Plomberie', 12000, 4.5, 2));
  await screen.findByRole('button', { name: 'Choisir Benali Plomberie' });
  expect(screen.queryByText(t.moinsCher)).toBeNull();
  expect(screen.queryByText(t.mieuxNote)).toBeNull();
});

test('choisir un artisan demande une confirmation avant d’accepter son offre', async () => {
  ouvrirOffres(offre(1, 'Benali Plomberie', 12000), offre(2, 'Girard Dépannage', 14000));
  fireEvent.click(await screen.findByRole('button', { name: 'Choisir Girard Dépannage' }));
  const fenetre = await screen.findByRole('dialog');
  expect(within(fenetre).getByText(t.confirmationTitre)).toBeTruthy();
  expect(within(fenetre).getByText(/Girard Dépannage pour 140/)).toBeTruthy();
});
