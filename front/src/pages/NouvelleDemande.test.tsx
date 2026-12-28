import { cleanup, fireEvent, screen } from '@testing-library/react';
import { afterEach, expect, test } from 'vitest';
import { fauxServeur, pageDe, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { textes } from '../textes';

const { nouvelleDemande: t, commun } = textes;

afterEach(cleanup);

function ouvrirFormulaire() {
  fauxServeur({
    'GET /api/auth/session': [200, { utilisateur: utilisateur('CLIENT') }],
    'GET /api/utilisateurs/moi/notifications/non-lues': [200, { nombre: 0 }],
    'GET /api/utilisateurs/moi/adresses': [200, []],
    'GET /api/categories?page=0&taille=50': [200, pageDe({ id: 1, nom: 'Plomberie' })],
    'GET /api/specialites?page=0&taille=50': [
      200,
      pageDe({ id: 11, categorieId: 1, nom: 'Plomberie', generale: true }),
    ],
  });
  ouvrirSite('/demandes/nouvelle');
}

const etapeVisible = (titre: string) => screen.getByRole('heading', { level: 2, name: titre });
const continuer = () => fireEvent.click(screen.getByRole('button', { name: commun.continuer }));
const retour = () => fireEvent.click(screen.getByRole('button', { name: commun.retourEtape }));
const valeur = (etiquette: RegExp) =>
  (screen.getByLabelText(etiquette) as HTMLInputElement | HTMLSelectElement).value;
const saisir = (etiquette: RegExp, texte: string) =>
  fireEvent.change(screen.getByLabelText(etiquette), { target: { value: texte } });

test('« Continuer » vérifie seulement les champs de l’étape en cours', async () => {
  ouvrirFormulaire();
  await screen.findByText(commun.etapeSur(1, 3));
  continuer();
  expect(await screen.findByRole('alert')).toBeTruthy();
  expect(etapeVisible(t.etapeMetier)).toBeTruthy();
  expect(screen.queryByRole('heading', { level: 2, name: t.etapeProbleme })).toBeNull();
});

test('le brouillon traverse les trois étapes : revenir en arrière ne perd rien', async () => {
  ouvrirFormulaire();
  await screen.findByLabelText(new RegExp(`^${t.metier}`));
  saisir(new RegExp(`^${t.metier}`), '11');
  continuer();
  expect(etapeVisible(t.etapeProbleme)).toBeTruthy();
  expect(screen.getByText(commun.etapeSur(2, 3))).toBeTruthy();
  saisir(new RegExp(`^${t.champTitre}`), 'Fuite sous l’évier');
  saisir(new RegExp(`^${t.description}`), 'L’eau coule dès que j’ouvre le robinet.');
  continuer();
  expect(etapeVisible(t.etapeQuandOu)).toBeTruthy();
  saisir(new RegExp(`^${t.budgetUnique}`), '120');
  retour();
  retour();
  expect(etapeVisible(t.etapeMetier)).toBeTruthy();
  expect(valeur(new RegExp(`^${t.metier}`))).toBe('11');
  continuer();
  expect(valeur(new RegExp(`^${t.champTitre}`))).toBe('Fuite sous l’évier');
  expect(valeur(new RegExp(`^${t.description}`))).toBe('L’eau coule dès que j’ouvre le robinet.');
  continuer();
  expect(valeur(new RegExp(`^${t.budgetUnique}`))).toBe('120');
});

test('le budget reste facultatif, à la dernière étape', async () => {
  ouvrirFormulaire();
  await screen.findByText(commun.etapeSur(1, 3));
  const budget = screen.getByLabelText(new RegExp(`^${t.budgetUnique}`));
  expect(budget.closest('section')?.querySelector('h2')?.textContent).toBe(t.etapeQuandOu);
  expect(budget.getAttribute('aria-required')).not.toBe('true');
});
