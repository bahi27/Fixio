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

const attestation = {
  id: 5,
  nomFichier: 'decennale.pdf',
  typeMime: 'application/pdf',
  tailleOctets: 10,
  assurance: true,
  envoyeLe: '2026-12-01T10:00:00Z',
  supprimerApres: null,
};
const DOCUMENTS = '/api/artisans/moi/profil/documents';

const ouvrir = (lu: object, documents: object[] = []) => {
  const appels = fauxServeur({
    'GET /api/auth/session': [200, { utilisateur: utilisateur('ARTISAN') }],
    'GET /api/csrf': [200, { jetonCsrf: 'abc' }],
    'GET /api/artisans/moi/profil': [200, lu],
    'PUT /api/artisans/moi/profil': [200, lu],
    [`GET ${DOCUMENTS}`]: [200, documents],
    [`POST ${DOCUMENTS}?assurance=true`]: [201, attestation],
    'GET /api/categories?page=0&taille=50': [200, pageDe({ id: 1, nom: 'Plomberie' })],
    'GET /api/specialites?page=0&taille=50': [
      200,
      pageDe({ id: 1, categorieId: 1, nom: 'Fuite' }, { id: 2, categorieId: 1, nom: 'Tableau' }),
    ],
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

it('demande l’attestation d’assurance qui manque et refuse un format inconnu avant l’envoi', async () => {
  const appels = ouvrir(profil);
  const envois = () => appels.filter(({ methode }) => methode === 'POST').length;
  const champ = await screen.findByLabelText(textes.attestation.ajouter);
  const texte = new File(['a'], 'a.txt', { type: 'text/plain' });
  fireEvent.change(champ, { target: { files: [texte] } });
  expect(await screen.findByText(textes.erreurs.documentFormat)).toBeTruthy();
  expect(envois()).toBe(0);
  const pdf = new File(['%PDF-'], 'decennale.pdf', { type: 'application/pdf' });
  fireEvent.change(champ, { target: { files: [pdf] } });
  expect(await screen.findByText(textes.attestation.envoyee)).toBeTruthy();
  expect(envois()).toBe(1);
});

it('ne réclame plus l’attestation une fois envoyée', async () => {
  ouvrir(profil, [attestation]);
  expect(await screen.findByText('decennale.pdf')).toBeTruthy();
  expect(screen.queryByText(textes.attestation.manque)).toBeNull();
  expect(screen.getByLabelText(textes.attestation.remplacer)).toBeTruthy();
});

it('montre chaque métier une seule fois, sans reste du chargement', async () => {
  const deux = [profil.specialites[0], { ...profil.specialites[0], specialiteId: 2 }];
  ouvrir({ ...profil, specialites: deux });
  expect(await screen.findByText('Fuite')).toBeTruthy();
  expect(screen.getByText('Tableau')).toBeTruthy();
  expect(screen.queryByText('…')).toBeNull();
});
