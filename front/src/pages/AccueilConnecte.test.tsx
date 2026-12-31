import { cleanup, screen, within } from '@testing-library/react';
import { afterEach, expect, test } from 'vitest';
import { fauxServeur, pageDe, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { textes } from '../textes';

const t = textes.accueil.connecte;
const CATALOGUE = {
  'GET /api/categories?page=0&taille=50': [200, pageDe({ id: 1, nom: 'Plomberie' })],
  'GET /api/specialites?page=0&taille=50': [
    200,
    pageDe({ id: 11, categorieId: 1, nom: 'Plomberie', generale: true }),
  ],
} satisfies Parameters<typeof fauxServeur>[0];

const demande = (id: number, titre: string, champs: object = {}) => ({
  id,
  specialiteId: 11,
  precisionMetier: null,
  titre,
  statut: 'PUBLIEE',
  creeLe: new Date().toISOString(),
  offresEnAttente: 0,
  prixMinCentimes: null,
  artisansEnAttente: [],
  mission: null,
  ...champs,
});

const FUITE = demande(1, 'Fuite sous l’évier', {
  offresEnAttente: 2,
  prixMinCentimes: 12000,
  artisansEnAttente: [{ nomAffichage: 'Benali Plomberie' }, { nomAffichage: 'Girard Dépannage' }],
});
const SERRURE = demande(2, 'Changer la serrure', {
  statut: 'ATTRIBUEE',
  mission: {
    id: 7,
    statut: 'PLANIFIEE',
    datePlanifiee: '2027-01-08T10:00:00Z',
    artisanNomAffichage: 'Moreau Serrurerie',
  },
});
const RENDEZ_VOUS = {
  missionId: 7,
  datePlanifiee: '2027-01-08T10:00:00Z',
  titreDemande: 'Changer la serrure',
  ville: 'Lyon',
  artisanNomAffichage: 'Moreau Serrurerie',
};

afterEach(cleanup);

function ouvrirAccueilClient(accueil: object) {
  fauxServeur({
    'GET /api/auth/session': [200, { utilisateur: utilisateur('CLIENT') }],
    'GET /api/clients/moi/accueil': [200, accueil],
    ...CATALOGUE,
  });
  ouvrirSite('/');
}

test('le client voit qui lui a répondu, son prochain rendez-vous et toutes ses demandes', async () => {
  ouvrirAccueilClient({ demandes: [FUITE, SERRURE], prochainRendezVous: RENDEZ_VOUS });

  await screen.findByRole('heading', { level: 1, name: t.bonjour('Camille') });
  const reponses = await screen.findByRole('region', { name: t.reponses(2) });
  expect(reponses.textContent).toMatch(/à partir de 120\s€/);
  expect(within(reponses).getByRole('link', { name: t.comparer }).getAttribute('href')).toBe(
    '/demandes/1',
  );
  const rendezVous = screen.getByRole('region', { name: t.prochainRendezVous });
  expect(rendezVous.textContent).toContain('Moreau Serrurerie');
  const lignes = within(screen.getByRole('region', { name: t.toutesDemandes })).getAllByRole(
    'link',
  );
  expect(lignes[0]?.textContent).toContain(t.etats.reponses(2));
  expect(lignes[1]?.textContent).toContain(t.etats.rendezVous);
  expect(lignes[1]?.getAttribute('href')).toBe('/missions/7');
});

test('sans offre ni rendez-vous, les deux blocs disparaissent : rien n’est inventé', async () => {
  ouvrirAccueilClient({ demandes: [demande(3, 'Repeindre la chambre')], prochainRendezVous: null });

  await screen.findByText(t.etats.attente);
  expect(screen.queryByRole('region', { name: /vous (a|ont) répondu/ })).toBeNull();
  expect(screen.queryByRole('region', { name: t.prochainRendezVous })).toBeNull();
});

test('un client sans demande est invité à en déposer une', async () => {
  ouvrirAccueilClient({ demandes: [], prochainRendezVous: null });

  await screen.findByText(t.aucuneDemande);
  expect(screen.getByRole('link', { name: textes.accueil.deposer })).toBeTruthy();
});

test('l’artisan voit ses rendez-vous, sans adresse, et les nouvelles demandes de ses métiers', async () => {
  fauxServeur({
    'GET /api/auth/session': [200, { utilisateur: utilisateur('ARTISAN') }],
    'GET /api/artisans/moi/accueil': [
      200,
      { rendezVous: [RENDEZ_VOUS], nouvellesDemandes: [], profilVerifie: true, aUnMetier: true },
    ],
    ...CATALOGUE,
  });
  ouvrirSite('/');

  const rendezVous = await screen.findByRole('region', { name: t.artisan.titre });
  const lien = within(rendezVous).getByRole('link');
  expect(lien.getAttribute('href')).toBe('/artisan/missions/7');
  expect(lien.textContent).toContain('Lyon');
  expect(screen.getByText(t.artisan.aucuneDemande)).toBeTruthy();
});

test('un artisan sans métier est invité à en ajouter un pour voir des demandes', async () => {
  fauxServeur({
    'GET /api/auth/session': [200, { utilisateur: utilisateur('ARTISAN') }],
    'GET /api/artisans/moi/accueil': [
      200,
      { rendezVous: [], nouvellesDemandes: [], profilVerifie: true, aUnMetier: false },
    ],
    ...CATALOGUE,
  });
  ouvrirSite('/');

  await screen.findByText(t.artisan.sansMetier);
  const lien = screen.getByRole('link', { name: t.artisan.ajouterMetier });
  expect(lien.getAttribute('href')).toBe('/artisan/profil');
  expect(screen.queryByText(t.artisan.aucuneDemande)).toBeNull();
});
