import { beforeEach, expect, it } from 'vitest';
import { fauxServeur, refus } from '../tests/serveur';
import { oublierJetonCsrf } from './client';
import { creerDepuisSaisie } from './creationDemande';
import type { Saisie } from './creationDemande';

const DEMANDES = '/api/clients/moi/demandes';
const ADRESSES = '/api/utilisateurs/moi/adresses';
const adresse = { rue: '1 rue Haute', codePostal: '69001', ville: 'Lyon' };
const date = '2030-06-15T10:00:00Z';
const besoin = {
  specialiteId: 3,
  titre: 'Fuite',
  description: 'Sous l’évier',
  budgetMinCentimes: 5000,
  budgetMaxCentimes: 9000,
  urgence: 'NORMALE' as const,
  dateInterventionSouhaitee: date,
  precisionMetier: null,
};
const demande = {
  ...besoin,
  id: 7,
  codePostal: '69001',
  ville: 'Lyon',
  statut: 'BROUILLON',
  creeLe: date,
};
const communes = {
  'GET /api/csrf': [200, { jetonCsrf: 'abc' }] as [number, unknown],
  [`POST ${ADRESSES}`]: [201, { ...adresse, id: 4, pays: 'France', parDefaut: false }] as [
    number,
    unknown,
  ],
  [`POST ${DEMANDES}`]: [201, demande] as [number, unknown],
  [`POST ${DEMANDES}/7/publication`]: [200, demande] as [number, unknown],
};
const saisie: Saisie = { besoin, adresse, photos: [] };
const photo = new File(['contenu'], 'evier.jpg', { type: 'image/jpeg' });

beforeEach(oublierJetonCsrf);

it('crée l’adresse, le brouillon, la photo, puis publie', async () => {
  const appels = fauxServeur({
    ...communes,
    [`POST ${DEMANDES}/7/pieces-jointes`]: [201, { id: 1, nomFichier: 'evier.jpg' }],
  });
  const resultat = await creerDepuisSaisie({ ...saisie, photos: [photo] }, new Map());
  expect(resultat).toEqual({ id: 7, publiee: true, photosRefusees: [] });
  const envois = appels.filter(({ methode }) => methode === 'POST').map(({ chemin }) => chemin);
  expect(envois).toEqual([
    ADRESSES,
    DEMANDES,
    `${DEMANDES}/7/pieces-jointes`,
    `${DEMANDES}/7/publication`,
  ]);
});

it('garde le brouillon sans le publier si une photo est refusée', async () => {
  fauxServeur({
    ...communes,
    [`POST ${DEMANDES}/7/pieces-jointes`]: [400, refus("L'image est illisible")],
  });
  const resultat = await creerDepuisSaisie({ ...saisie, photos: [photo] }, new Map());
  expect(resultat).toEqual({ id: 7, publiee: false, photosRefusees: ['evier.jpg'] });
});

it('ne crée pas deux fois l’adresse quand la demande échoue puis réussit', async () => {
  const appels = fauxServeur({
    ...communes,
    [`POST ${DEMANDES}`]: [
      [500, refus('panne')],
      [201, demande],
    ],
  });
  const creees = new Map<string, number>();
  await expect(creerDepuisSaisie(saisie, creees)).rejects.toThrow();
  await creerDepuisSaisie(saisie, creees);
  expect(appels.filter(({ chemin }) => chemin === ADRESSES)).toHaveLength(1);
});
