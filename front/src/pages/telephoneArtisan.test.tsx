import { cleanup, fireEvent, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, expect, it } from 'vitest';
import { oublierJetonCsrf } from '../api/client';
import { fauxServeur, pageDe, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { textes } from '../textes';

const { artisan: t } = textes;
const ARTISAN = utilisateur('ARTISAN');
const DETAIL = {
  demande: {
    id: 3,
    specialiteId: 11,
    precisionMetier: null,
    titre: 'Fuite sous l’évier',
    description: 'L’eau coule.',
    urgence: 'NORMALE',
    dateInterventionSouhaitee: '2030-01-06T00:00:00Z',
    ville: 'Lyon',
    codePostal: '69003',
    statut: 'PUBLIEE',
    creeLe: '2029-12-20T10:00:00Z',
  },
  piecesJointes: [],
};

beforeEach(oublierJetonCsrf);
afterEach(cleanup);

function ouvrirDemande(telephone: string | null) {
  const appels = fauxServeur({
    'GET /api/auth/session': [200, { utilisateur: { ...ARTISAN, telephone } }],
    'GET /api/utilisateurs/moi/notifications/non-lues': [200, { nombre: 0 }],
    'GET /api/csrf': [200, { jetonCsrf: 'jeton' }],
    'GET /api/artisans/moi/demandes/3': [200, DETAIL],
    'GET /api/categories?page=0&taille=50': [200, pageDe({ id: 1, nom: 'Plomberie' })],
    'GET /api/specialites?page=0&taille=50': [
      200,
      pageDe({ id: 11, categorieId: 1, nom: 'Plomberie', generale: true }),
    ],
    'PUT /api/utilisateurs/moi': [200, { ...ARTISAN, telephone: '0611223344' }],
  });
  ouvrirSite('/artisan/demandes/3');
  return appels;
}

it('un artisan sans numéro l’ajoute avant de pouvoir proposer une offre', async () => {
  const appels = ouvrirDemande(null);
  expect(await screen.findByText(t.telephoneAvantOffre)).toBeTruthy();
  expect(screen.queryByRole('button', { name: t.offreTitre })).toBeNull();
  fireEvent.change(screen.getByLabelText(/^Téléphone/), { target: { value: '0611223344' } });
  fireEvent.click(screen.getByRole('button', { name: t.enregistrerTelephone }));
  expect(await screen.findByRole('button', { name: t.offreTitre })).toBeTruthy();
  const envoi = appels.find((appel) => appel.methode === 'PUT');
  expect(envoi?.corps).toEqual({
    email: ARTISAN.email,
    nom: ARTISAN.nom,
    prenom: ARTISAN.prenom,
    telephone: '0611223344',
  });
});

it('un artisan qui a donné son numéro propose son offre sans détour', async () => {
  ouvrirDemande('0611223344');
  expect(await screen.findByRole('button', { name: t.offreTitre })).toBeTruthy();
  await waitFor(() => expect(screen.queryByText(t.telephoneAvantOffre)).toBeNull());
});
