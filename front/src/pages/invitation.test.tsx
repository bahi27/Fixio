import { cleanup, fireEvent, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { oublierJetonCsrf } from '../api/client';
import { fauxServeur, pageDe, refus, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { textes } from '../textes';

const { adminInvitation, invitation, inscription, profil } = textes;
const SESSION = 'GET /api/auth/session';
const LECTURE = 'POST /api/auth/invitation';
const ACCEPTATION = 'POST /api/auth/invitation/acceptation';
const JETON = 'AbCdEfGhIjKlMnOpQrStUv_-12';
const LIEN = `https://exemple.fr/invitation#jeton=${JETON}`;
const visiteur: [number, unknown] = [401, refus('Authentification requise')];
const categorie = (id: number, nom: string) => ({ id, nom, description: null, icone: null });
const METIERS: Record<string, [number, unknown]> = {
  'GET /api/categories?page=0&taille=50': [
    200,
    pageDe(categorie(1, 'Plomberie'), categorie(2, 'Autre')),
  ],
  'GET /api/specialites?page=0&taille=50': [
    200,
    pageDe(
      { id: 5, categorieId: 1, nom: 'Plomberie', generale: true },
      { id: 6, categorieId: 2, nom: 'Autre', generale: true },
    ),
  ],
};
const fiche = {
  numeroSiret: '73282932000074',
  telephone: '06 11 22 33 44',
  nomAffichage: 'Plomberie Haute',
  villeIntervention: 'Lyon',
  specialiteId: 5,
};

const saisir = (etiquette: string, value: string) =>
  fireEvent.change(screen.getByLabelText(etiquette), { target: { value } });
const cliquer = (name: string) => fireEvent.click(screen.getByRole('button', { name }));

beforeEach(oublierJetonCsrf);
afterEach(cleanup);

describe('inviter un artisan', () => {
  it('prépare un SMS avec le numéro et le lien, sans proposer le métier Autre', async () => {
    const appels = fauxServeur({
      ...METIERS,
      [SESSION]: [200, { utilisateur: utilisateur('ADMIN') }],
      'GET /api/csrf': [200, { jetonCsrf: 'abc' }],
      'POST /api/admin/invitations': [201, { lien: LIEN, resultatAnnuaire: 'ACTIF' }],
    });
    ouvrirSite('/admin/invitations');
    await screen.findByRole('option', { name: 'Plomberie' });
    expect(screen.queryByRole('option', { name: 'Autre' })).toBeNull();
    saisir(profil.siret, '732 829 320 00074');
    saisir(adminInvitation.telephone, fiche.telephone);
    saisir(profil.metier, '5');
    saisir(profil.nomAffichage, fiche.nomAffichage);
    saisir(profil.ville, fiche.villeIntervention);
    cliquer(adminInvitation.creer);
    const sms = await screen.findByRole('link', { name: adminInvitation.envoyerSms });
    expect(sms.getAttribute('href')).toBe(
      `sms:0611223344?&body=${encodeURIComponent(adminInvitation.sms(LIEN))}`,
    );
    expect(appels.at(-1)?.corps).toEqual(fiche);
  });
});

describe('page de l’artisan invité', () => {
  it('montre la fiche déjà remplie et envoie ce que l’artisan complète', async () => {
    const appels = fauxServeur({
      ...METIERS,
      [SESSION]: visiteur,
      [LECTURE]: [200, fiche],
      [ACCEPTATION]: [204],
      'POST /api/auth/connexion': [400, refus('Indisponible')],
    });
    const routeur = ouvrirSite(`/invitation#jeton=${JETON}`);
    expect(await screen.findByText(fiche.nomAffichage)).toBeTruthy();
    saisir(profil.tarif, '45');
    saisir(profil.experience, '3');
    saisir(inscription.prenom, 'Luc');
    saisir(inscription.nom, 'Durand');
    saisir(inscription.email, 'luc@exemple.fr');
    saisir(inscription.motDePasse, 'une suite de mots');
    cliquer(invitation.envoyer);
    // La connexion échoue ici : le compte existe quand même, l'artisan est mené à la connexion.
    expect(await screen.findByText(inscription.compteCree)).toBeTruthy();
    expect(routeur.state.location.pathname).toBe('/connexion');
    expect(appels.find(({ chemin }) => chemin.endsWith('/acceptation'))?.corps).toEqual({
      jeton: JETON,
      tarifHoraireIndicatifCentimes: 4500,
      anneesExperience: 3,
      prenom: 'Luc',
      nom: 'Durand',
      email: 'luc@exemple.fr',
      motDePasse: 'une suite de mots',
    });
  });

  it('explique un lien expiré et un lien incomplet', async () => {
    fauxServeur({ [SESSION]: visiteur, [LECTURE]: [400, refus('Ce lien n’est plus valable')] });
    ouvrirSite(`/invitation#jeton=${JETON}`);
    expect(await screen.findByText('Ce lien n’est plus valable')).toBeTruthy();
    cleanup();
    ouvrirSite('/invitation');
    expect(await screen.findByText(invitation.lienAbsent)).toBeTruthy();
  });
});
