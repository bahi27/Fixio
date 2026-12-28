import { cleanup, fireEvent, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, expect, it } from 'vitest';
import { oublierJetonCsrf } from '../api/client';
import { fauxServeur, pageDe, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { textes } from '../textes';

const { profil: t, monCompte } = textes;
const profil = {
  id: 9,
  nomAffichage: 'Plomberie Haute',
  numeroSiret: '73282932000074',
  villeIntervention: 'Lyon',
  description: 'Je me déplace vite.',
  disponible: false,
  noteMoyenne: 4.6,
  nombreAvis: 18,
  statutVerification: 'VERIFIE',
  motifRefus: null,
  specialites: [
    {
      specialiteId: 1,
      tarifHoraireIndicatifCentimes: 4500,
      anneesExperience: 8,
      precisionMetier: null,
    },
  ],
  moyensPaiement: ['VIREMENT', 'CHEQUE'],
};

const ouvrir = (lu: object) => {
  const appels = fauxServeur({
    'GET /api/auth/session': [200, { utilisateur: utilisateur('ARTISAN') }],
    'GET /api/csrf': [200, { jetonCsrf: 'abc' }],
    'GET /api/artisans/moi/profil': [200, lu],
    'PUT /api/artisans/moi/profil': [200, lu],
    'GET /api/artisans/moi/avis?page=0&taille=20': [200, pageDe([])],
  });
  ouvrirSite('/artisan/profil');
  return appels;
};

beforeEach(oublierJetonCsrf);
afterEach(cleanup);

it('« Modifier » n’ouvre que la ville et garde le reste du profil, indisponibilité comprise', async () => {
  const appels = ouvrir(profil);
  fireEvent.click(await screen.findByRole('button', { name: /Modifier ?: Où je travaille/ }));
  expect(screen.queryByLabelText(t.description, { exact: false })).toBeNull();
  fireEvent.change(screen.getByLabelText(t.ville), { target: { value: 'Villeurbanne' } });
  fireEvent.click(screen.getByRole('button', { name: monCompte.valider }));
  await waitFor(() => expect(screen.queryByLabelText(t.ville)).toBeNull());
  expect(appels.find((appel) => appel.methode === 'PUT')?.corps).toEqual({
    nomAffichage: 'Plomberie Haute',
    villeIntervention: 'Villeurbanne',
    description: 'Je me déplace vite.',
    disponible: false,
  });
});

it('montre la note réelle et les moyens de paiement choisis', async () => {
  ouvrir(profil);
  expect(await screen.findByText('Virement, Chèque')).toBeTruthy();
  expect(screen.getByLabelText(textes.avis.note('4,6', 18))).toBeTruthy();
});

it('ouvre d’emblée les métiers quand l’artisan n’en a aucun', async () => {
  ouvrir({ ...profil, specialites: [] });
  const bouton = await screen.findByRole('button', { name: /Fermer ?: Mes métiers/ });
  expect(bouton.getAttribute('aria-expanded')).toBe('true');
});
