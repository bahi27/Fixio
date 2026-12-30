import { cleanup, fireEvent, screen, waitFor } from '@testing-library/react';
import { afterEach, expect, test } from 'vitest';
import { oublierJetonCsrf } from '../api/client';
import { fauxServeur, pageDe, refus, utilisateur } from '../tests/serveur';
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

test('un visiteur décrit son problème, ouvre son compte, puis retrouve sa demande', async () => {
  oublierJetonCsrf();
  const date = '2030-06-15T10:00:00Z';
  const appels = fauxServeur({
    'GET /api/auth/session': [401, refus('Authentification requise')],
    'GET /api/utilisateurs/moi/notifications/non-lues': [200, { nombre: 0 }],
    'GET /api/categories?page=0&taille=50': [200, pageDe({ id: 1, nom: 'Plomberie' })],
    'GET /api/specialites?page=0&taille=50': [
      200,
      pageDe({ id: 11, categorieId: 1, nom: 'Plomberie', generale: true }),
    ],
    'POST /api/auth/connexion': [200, { utilisateur: utilisateur('CLIENT') }],
    'GET /api/csrf': [200, { jetonCsrf: 'abc' }],
    'POST /api/utilisateurs/moi/adresses': [
      201,
      {
        id: 4,
        rue: '1 rue Haute',
        codePostal: '69001',
        ville: 'Lyon',
        pays: 'France',
        parDefaut: false,
      },
    ],
    'POST /api/clients/moi/demandes': [
      201,
      {
        id: 7,
        specialiteId: 11,
        titre: 'Fuite',
        description: 'Sous l’évier',
        budgetMinCentimes: null,
        budgetMaxCentimes: null,
        urgence: 'NORMALE',
        dateInterventionSouhaitee: date,
        codePostal: '69001',
        ville: 'Lyon',
        statut: 'BROUILLON',
        creeLe: date,
      },
    ],
  });
  const routeur = ouvrirSite('/demandes/nouvelle');
  await screen.findByLabelText(new RegExp(`^${t.metier}`));
  saisir(new RegExp(`^${t.metier}`), '11');
  continuer();
  saisir(new RegExp(`^${t.champTitre}`), 'Fuite');
  saisir(new RegExp(`^${t.description}`), 'Sous l’évier');
  continuer();
  saisir(new RegExp(`^${t.date}`), '2030-06-15');
  saisir(new RegExp(`^${t.rue}`), '1 rue Haute');
  saisir(new RegExp(`^${t.codePostal}`), '69001');
  saisir(new RegExp(`^${t.ville}`), 'Lyon');
  continuer();
  fireEvent.click(await screen.findByRole('button', { name: t.jaiUnCompte }));
  saisir(new RegExp(`^${textes.connexion.email}`), 'camille@exemple.fr');
  saisir(new RegExp(`^${textes.connexion.motDePasse}`), 'une suite de mots');
  fireEvent.click(screen.getByRole('button', { name: textes.connexion.envoyer }));
  expect(await screen.findByRole('heading', { name: t.prete })).toBeTruthy();
  fireEvent.click(screen.getByRole('button', { name: t.garder }));
  await waitFor(() => expect(routeur.state.location.pathname).toBe('/demandes/7'));
  expect(await screen.findByText(t.brouillonGarde)).toBeTruthy();
  expect(appels.some(({ chemin }) => chemin.endsWith('/publication'))).toBe(false);
});
