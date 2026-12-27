import { cleanup, screen, waitFor, within } from '@testing-library/react';
import { afterEach, expect, test } from 'vitest';
import { fauxServeur, pageDe, refus, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { METIERS_EN_AVANT } from '../composants/TuilesMetiers';
import { textes } from '../textes';

const { accueil } = textes;
const CATALOGUE = {
  'GET /api/categories?page=0&taille=50': [
    200,
    pageDe({ id: 1, nom: 'Plomberie' }, { id: 2, nom: 'Peinture' }, { id: 3, nom: 'Autre' }),
  ],
  'GET /api/specialites?page=0&taille=50': [
    200,
    pageDe(
      { id: 10, categorieId: 1, nom: 'Fuite' },
      { id: 11, categorieId: 1, nom: 'Plomberie', generale: true },
      { id: 21, categorieId: 2, nom: 'Peinture', generale: true },
      { id: 31, categorieId: 3, nom: 'Autre', generale: true },
    ),
  ],
} satisfies Parameters<typeof fauxServeur>[0];

afterEach(cleanup);

test('un visiteur voit les domaines mis en avant, dans l’ordre, puis les explications', async () => {
  fauxServeur({ 'GET /api/auth/session': [401, refus('')], ...CATALOGUE });
  ouvrirSite('/');
  const besoins = await screen.findByRole('region', { name: accueil.besoins.titre });
  await waitFor(() => expect(within(besoins).getAllByRole('link')).toHaveLength(3));
  expect(
    within(besoins)
      .getAllByRole('link')
      .map((tuile) => [tuile.querySelector('strong')?.textContent, tuile.getAttribute('href')]),
  ).toEqual([
    ['Plomberie', '/demandes/nouvelle?domaine=1'],
    ['Peinture', '/demandes/nouvelle?domaine=2'],
    [accueil.besoins.autre, '/demandes/nouvelle?domaine=3'],
  ]);
  expect(screen.getByRole('img', { name: accueil.illustration })).toBeTruthy();
  for (const { titre } of [
    accueil.etapes,
    accueil.confiance,
    accueil.questions,
    accueil.artisans,
  ]) {
    expect(screen.getByRole('heading', { level: 2, name: titre })).toBeTruthy();
  }
  for (const [question] of accueil.questions.liste) expect(screen.getByText(question)).toBeTruthy();
});

test('les huit tuiles suivent l’ordre fixé, quel que soit l’ordre du catalogue', async () => {
  const noms = METIERS_EN_AVANT.map(([nom]) => nom);
  const catalogue = [...noms, 'Vitrerie'].reverse().map((nom, rang) => ({ id: rang + 1, nom }));
  fauxServeur({
    'GET /api/auth/session': [401, refus('')],
    'GET /api/categories?page=0&taille=50': [200, pageDe(...catalogue)],
    'GET /api/specialites?page=0&taille=50': [200, pageDe()],
  });
  ouvrirSite('/');
  const besoins = await screen.findByRole('region', { name: accueil.besoins.titre });
  await waitFor(() => expect(within(besoins).getAllByRole('link')).toHaveLength(8));
  expect(
    within(besoins)
      .getAllByRole('link')
      .map((tuile) => tuile.querySelector('strong')?.textContent),
  ).toEqual([
    'Plomberie',
    'Électricité',
    'Serrurerie',
    'Chauffage',
    'Peinture',
    'Menuiserie',
    'Électroménager',
    accueil.besoins.autre,
  ]);
});

test('un client retrouve les tuiles sans les explications', async () => {
  fauxServeur({
    'GET /api/auth/session': [200, { utilisateur: utilisateur('CLIENT') }],
    'GET /api/clients/moi/demandes?page=0': [200, pageDe()],
    ...CATALOGUE,
  });
  ouvrirSite('/');
  await screen.findByRole('button', { name: /^Menu de / });
  expect(screen.getByRole('heading', { name: accueil.besoins.titre })).toBeTruthy();
  expect(screen.queryByRole('heading', { name: accueil.etapes.titre })).toBeNull();
});

test('le domaine choisi sur l’accueil est présélectionné, seuls les métiers généraux sont proposés', async () => {
  fauxServeur({
    'GET /api/auth/session': [200, { utilisateur: utilisateur('CLIENT') }],
    'GET /api/utilisateurs/moi/adresses': [200, []],
    ...CATALOGUE,
  });
  ouvrirSite('/demandes/nouvelle?domaine=2');
  const metier = await screen.findByRole('combobox', {
    name: new RegExp(textes.nouvelleDemande.metier),
  });
  const choix = [...metier.querySelectorAll('option')].map(({ textContent }) => textContent);
  expect(choix).toEqual([textes.commun.choisir, 'Peinture', 'Plomberie', 'Autre']);
  expect((metier as HTMLSelectElement).selectedOptions[0]?.textContent).toBe('Peinture');
});

test('la tuile Autre besoin présélectionne Autre, qui demande de préciser le besoin', async () => {
  fauxServeur({
    'GET /api/auth/session': [200, { utilisateur: utilisateur('CLIENT') }],
    'GET /api/utilisateurs/moi/adresses': [200, []],
    ...CATALOGUE,
  });
  ouvrirSite('/');
  const tuile = await screen.findByRole('link', { name: new RegExp(`^${accueil.besoins.autre}`) });
  await waitFor(() => expect(tuile.getAttribute('href')).toBe('/demandes/nouvelle?domaine=3'));
  ouvrirSite('/demandes/nouvelle?domaine=3');
  const precision = await screen.findByRole('textbox', {
    name: new RegExp(textes.nouvelleDemande.precisionMetier),
  });
  expect((precision as HTMLInputElement).required).toBe(true);
  expect(precision.getAttribute('maxlength')).toBe('100');
});
