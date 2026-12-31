import { cleanup, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { oublierJetonCsrf } from '../api/client';
import { erreurMotif } from '../composants/ActionMotif';
import { fauxServeur, pageDe, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { textes } from '../textes';
import { versPeriode } from './AdminJournal';

const SESSION = 'GET /api/auth/session';
const ADMIN: [number, unknown] = [200, { utilisateur: utilisateur('ADMIN') }];
const CSRF = 'GET /api/csrf';
const date = '2030-06-15T10:00:00Z';
const { admin, comptes, erreurs } = textes;

const cliquer = (name: string) => fireEvent.click(screen.getByRole('button', { name }));
const fenetre = (nom: string) => within(screen.getByRole('dialog', { name: nom, hidden: true }));

beforeEach(oublierJetonCsrf);
afterEach(cleanup);

const artisan = {
  id: 9,
  utilisateurId: 4,
  nomAffichage: 'Plomberie Haute',
  numeroSiret: '73282932000074',
  villeIntervention: 'Lyon',
  description: null,
  statutVerification: 'EN_ATTENTE',
  resultatAnnuaire: 'INTROUVABLE',
  creeLe: date,
};

describe('vérification des artisans', () => {
  it('montre l’annuaire et les documents, et exige un motif pour refuser', async () => {
    const appels = fauxServeur({
      [SESSION]: ADMIN,
      'GET /api/admin/artisans/9': [200, artisan],
      'GET /api/admin/audit?cible=PROFIL_ARTISAN&cibleId=9&page=0': [200, pageDe()],
      'GET /api/admin/artisans/9/documents': [
        200,
        [
          {
            id: 4,
            nomFichier: 'kbis.pdf',
            typeMime: 'application/pdf',
            tailleOctets: 10,
            assurance: false,
            envoyeLe: date,
            supprimerApres: null,
          },
        ],
      ],
      [CSRF]: [200, { jetonCsrf: 'abc' }],
      'PUT /api/admin/artisans/9/verification': [200, {}],
    });
    ouvrirSite('/admin/artisans/9#documents');
    const lien = await screen.findByRole('link', { name: admin.telecharger('kbis.pdf') });
    expect(lien.getAttribute('href')).toBe('/api/admin/artisans/9/documents/4/contenu');
    expect(screen.getAllByText(admin.annuaires.INTROUVABLE)).toBeTruthy();
    cliquer(admin.refuserNom(artisan.nomAffichage));
    const dialogue = fenetre(admin.refuserTitre(artisan.nomAffichage));
    fireEvent.click(dialogue.getByRole('button', { name: admin.refuser, hidden: true }));
    expect(dialogue.getByText(erreurs.motifCourt(5))).toBeTruthy();
    fireEvent.change(dialogue.getByLabelText(admin.motifRefus), {
      target: { value: ' Kbis illisible ' },
    });
    fireEvent.click(dialogue.getByRole('button', { name: admin.refuser, hidden: true }));
    await waitFor(() => expect(appels.some(({ methode }) => methode === 'PUT')).toBe(true));
    const envoi = appels.find(({ methode }) => methode === 'PUT');
    expect(envoi?.corps).toEqual({ statut: 'REFUSE', motif: 'Kbis illisible' });
  });
});

describe('comptes', () => {
  const compte = (id: number, role: string, statut: string) => ({
    id,
    email: `c${id}@exemple.fr`,
    nom: 'Martin',
    prenom: 'Léa',
    telephone: null,
    role,
    statut,
    creeLe: date,
  });

  const compteOuvert = (id: number, role: string, statut: string) => ({
    [SESSION]: ADMIN,
    [`GET /api/admin/utilisateurs/${id}`]: [200, compte(id, role, statut)] as [number, unknown],
    [`GET /api/admin/audit?cible=UTILISATEUR&cibleId=${id}&page=0`]: [
      200,
      pageDe({
        id: 1,
        acteurId: 1,
        action: 'UTILISATEUR_REACTIVE',
        cible: 'UTILISATEUR',
        cibleId: id,
        detail: null,
        adresseIp: null,
        creeLe: date,
      }),
    ] as [number, unknown],
  });

  it('filtre la liste par l’adresse et ouvre la page du compte', async () => {
    fauxServeur({
      [SESSION]: ADMIN,
      'GET /api/admin/utilisateurs?page=0': [200, pageDe(compte(2, 'CLIENT', 'ACTIF'))],
      'GET /api/admin/utilisateurs?statut=SUSPENDU&page=0': [200, pageDe()],
    });
    ouvrirSite('/admin/comptes');
    const lien = await screen.findByRole('link', { name: 'c2@exemple.fr' });
    expect(lien.getAttribute('href')).toBe('/admin/comptes/2');
    fireEvent.change(screen.getByLabelText(admin.statut), { target: { value: 'SUSPENDU' } });
    cliquer(admin.filtrer);
    expect(await screen.findByText(comptes.vide)).toBeTruthy();
  });

  it('suspend un compte sans motif, et montre qui a agi sur lui', async () => {
    const appels = fauxServeur({
      ...compteOuvert(2, 'CLIENT', 'ACTIF'),
      [CSRF]: [200, { jetonCsrf: 'abc' }],
      'POST /api/admin/utilisateurs/2/suspension': [200, compte(2, 'CLIENT', 'SUSPENDU')],
    });
    ouvrirSite('/admin/comptes/2');
    await screen.findByRole('heading', { name: 'c2@exemple.fr' });
    cliquer(comptes.suspendreNom('c2@exemple.fr'));
    const dialogue = fenetre(comptes.suspendreTitre('c2@exemple.fr'));
    fireEvent.click(dialogue.getByRole('button', { name: comptes.suspendre, hidden: true }));
    await waitFor(() => expect(appels.some(({ methode }) => methode === 'POST')).toBe(true));
    expect(appels.find(({ methode }) => methode === 'POST')?.corps).toEqual({ motif: null });
    expect(screen.getByText(textes.journal.actions.UTILISATEUR_REACTIVE ?? '')).toBeTruthy();
    expect(screen.getByText(textes.detail.compte(1))).toBeTruthy();
  });

  it('montre les coordonnées du compte en clair sur sa fiche', async () => {
    fauxServeur(compteOuvert(2, 'CLIENT', 'ACTIF'));
    ouvrirSite('/admin/comptes/2');
    await screen.findByRole('heading', { name: 'c2@exemple.fr' });
    expect(screen.getByText('Léa Martin')).toBeTruthy();
    expect(screen.getByText(comptes.sansTelephone)).toBeTruthy();
  });

  it('montre les métiers d’un artisan sur la fiche de son compte', async () => {
    const fiche = {
      ...compte(4, 'ARTISAN', 'ACTIF'),
      specialites: [{ specialiteId: 1, precisionMetier: 'Vitrier' }],
    };
    fauxServeur({
      ...compteOuvert(4, 'ARTISAN', 'ACTIF'),
      'GET /api/admin/utilisateurs/4': [200, fiche],
    });
    ouvrirSite('/admin/comptes/4');
    expect(await screen.findByText('Vitrier')).toBeTruthy();
  });

  it('ne propose pas de suspendre un administrateur', async () => {
    fauxServeur(compteOuvert(3, 'ADMIN', 'ACTIF'));
    ouvrirSite('/admin/comptes/3');
    await screen.findByRole('heading', { name: 'c3@exemple.fr' });
    expect(
      screen.queryByRole('button', { name: comptes.suspendreNom('c3@exemple.fr') }),
    ).toBeNull();
  });
});

describe('règles de l’administration', () => {
  it.each([
    ['', true, erreurs.motifCourt(5)],
    ['abcd', true, erreurs.motifCourt(5)],
    ['', false, null],
    ['Spam', false, null],
    ['x'.repeat(501), false, erreurs.tropLong(500)],
    ['Litige ouvert', true, null],
  ])('motif « %s » (obligatoire : %s)', (motif, obligatoire, attendu) =>
    expect(erreurMotif(motif, obligatoire)).toBe(attendu),
  );

  it('convertit les jours du journal en une période qui couvre le dernier jour', () => {
    const periode = versPeriode({
      action: 'MISSION_ANNULEE',
      depuis: '2026-12-01',
      jusqua: '2026-12-02',
    });
    expect(periode.action).toBe('MISSION_ANNULEE');
    expect(Date.parse(periode.jusqua ?? '') - Date.parse(periode.depuis ?? '')).toBe(
      2 * 86_400_000 - 1,
    );
    expect(versPeriode({ depuis: 'hier' }).depuis).toBe('hier');
  });
});

describe('profil artisan refusé', () => {
  it('montre le motif, ses documents, et demande un nouvel examen', async () => {
    const profil = {
      id: 9,
      utilisateurId: 4,
      nomAffichage: 'Plomberie Haute',
      numeroSiret: '73282932000074',
      villeIntervention: 'Lyon',
      description: null,
      statutVerification: 'REFUSE',
      motifRefus: 'Kbis illisible',
      disponible: true,
      noteMoyenne: 0,
      nombreAvis: 0,
      specialites: [],
    };
    const appels = fauxServeur({
      [SESSION]: [200, { utilisateur: utilisateur('ARTISAN') }],
      'GET /api/artisans/moi/profil': [200, profil],
      'GET /api/artisans/moi/profil/documents': [200, []],
      'GET /api/categories?page=0&taille=50': [200, pageDe()],
      'GET /api/specialites?page=0&taille=50': [200, pageDe()],
      [CSRF]: [200, { jetonCsrf: 'abc' }],
      'POST /api/artisans/moi/profil/reexamen': [
        200,
        { ...profil, statutVerification: 'EN_ATTENTE', motifRefus: null },
      ],
    });
    ouvrirSite('/artisan/profil');
    expect(await screen.findByText('Kbis illisible')).toBeTruthy();
    expect(await screen.findByText(textes.documents.vide)).toBeTruthy();
    expect(screen.queryByLabelText(textes.documents.fichier)).toBeNull();
    cliquer(textes.profil.reexamen);
    await waitFor(() =>
      expect(appels.some(({ chemin }) => chemin.endsWith('/reexamen'))).toBe(true),
    );
  });
});
