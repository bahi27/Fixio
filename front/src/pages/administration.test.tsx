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
      'GET /api/admin/artisans?statut=EN_ATTENTE&page=0': [200, pageDe(artisan)],
      'GET /api/admin/artisans/9/documents': [
        200,
        [
          {
            id: 4,
            nomFichier: 'kbis.pdf',
            typeMime: 'application/pdf',
            tailleOctets: 10,
            envoyeLe: date,
            supprimerApres: null,
          },
        ],
      ],
      [CSRF]: [200, { jetonCsrf: 'abc' }],
      'PUT /api/admin/artisans/9/verification': [200, {}],
    });
    ouvrirSite('/admin/artisans');
    const lien = await screen.findByRole('link', { name: admin.telecharger('kbis.pdf') });
    expect(lien.getAttribute('href')).toBe('/api/admin/artisans/9/documents/4/contenu');
    expect(screen.getByText(admin.annuaires.INTROUVABLE)).toBeTruthy();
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
    emailMasque: `c${id}***@exemple.fr`,
    role,
    statut,
    creeLe: date,
  });

  it('filtre par l’adresse, suspend sans motif et ne propose rien pour un administrateur', async () => {
    const appels = fauxServeur({
      [SESSION]: ADMIN,
      'GET /api/admin/utilisateurs?page=0': [
        200,
        pageDe(compte(2, 'CLIENT', 'ACTIF'), compte(3, 'ADMIN', 'ACTIF')),
      ],
      'GET /api/admin/utilisateurs?statut=SUSPENDU&page=0': [200, pageDe()],
      [CSRF]: [200, { jetonCsrf: 'abc' }],
      'POST /api/admin/utilisateurs/2/suspension': [200, compte(2, 'CLIENT', 'SUSPENDU')],
    });
    ouvrirSite('/admin/comptes');
    await screen.findByRole('heading', { name: 'c2***@exemple.fr' });
    expect(
      screen.queryByRole('button', { name: comptes.suspendreNom('c3***@exemple.fr') }),
    ).toBeNull();
    cliquer(comptes.suspendreNom('c2***@exemple.fr'));
    const dialogue = fenetre(comptes.suspendreTitre('c2***@exemple.fr'));
    fireEvent.click(dialogue.getByRole('button', { name: comptes.suspendre, hidden: true }));
    await waitFor(() => expect(appels.some(({ methode }) => methode === 'POST')).toBe(true));
    expect(appels.find(({ methode }) => methode === 'POST')?.corps).toEqual({ motif: null });
    fireEvent.change(screen.getByLabelText(admin.statut), { target: { value: 'SUSPENDU' } });
    cliquer(admin.filtrer);
    expect(await screen.findByText(comptes.vide)).toBeTruthy();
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
      nomAffichage: 'Plomberie Haute',
      numeroSiret: '73282932000074',
      villeIntervention: 'Lyon',
      description: null,
      statutVerification: 'REFUSE',
      motifRefus: 'Kbis illisible',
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
