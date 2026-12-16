import { beforeEach, describe, expect, it, vi } from 'vitest';
import { z } from 'zod';
import { fauxServeur, refus, utilisateur } from '../tests/serveur';
import { textes } from '../textes';
import { appeler, oublierJetonCsrf, rien, surSessionPerdue } from './client';
import { connecter, deconnecter, lireSession } from './compte';
import { ErreurApi } from './erreurs';

const schema = z.object({ id: z.number() });
const csrf = (jetonCsrf: string): [number, unknown] => [200, { jetonCsrf }];

beforeEach(() => {
  oublierJetonCsrf();
  surSessionPerdue(() => undefined);
});

async function echec(promesse: Promise<unknown>): Promise<ErreurApi> {
  const erreur = await promesse.then(
    () => null,
    (raison: unknown) => raison,
  );
  if (!(erreur instanceof ErreurApi)) throw new Error('Une ErreurApi était attendue');
  return erreur;
}

describe('protection CSRF', () => {
  it('joint le jeton aux modifications et ne le demande qu’une fois', async () => {
    const appels = fauxServeur({ 'GET /api/csrf': csrf('abc'), 'POST /api/x': [200, { id: 1 }] });
    await appeler('POST', '/api/x', { schema, corps: { a: 1 } });
    await appeler('POST', '/api/x', { schema });
    expect(appels.map(({ chemin }) => chemin)).toEqual(['/api/csrf', '/api/x', '/api/x']);
    expect(appels[1]?.entetes.get('X-CSRF-Token')).toBe('abc');
    expect(appels[1]?.corps).toEqual({ a: 1 });
  });

  it('n’envoie pas de jeton pour une lecture', async () => {
    const appels = fauxServeur({ 'GET /api/x': [200, { id: 1 }] });
    await appeler('GET', '/api/x', { schema });
    expect(appels).toHaveLength(1);
    expect(appels[0]?.entetes.has('X-CSRF-Token')).toBe(false);
  });

  it('réessaie une fois quand la session a changé dans un autre onglet', async () => {
    const appels = fauxServeur({
      'GET /api/csrf': [csrf('ancien'), csrf('nouveau')],
      'POST /api/x': [
        [403, refus('Acces refuse')],
        [200, { id: 1 }],
      ],
    });
    await expect(appeler('POST', '/api/x', { schema })).resolves.toEqual({ id: 1 });
    expect(appels.at(-1)?.entetes.get('X-CSRF-Token')).toBe('nouveau');
  });

  it('ne réessaie pas un vrai refus', async () => {
    const appels = fauxServeur({
      'GET /api/csrf': csrf('abc'),
      'POST /api/x': [403, refus('Acces refuse')],
    });
    const erreur = await echec(appeler('POST', '/api/x', { schema }));
    expect(erreur.message).toBe(textes.erreurs.interdit);
    expect(appels.filter(({ methode }) => methode === 'POST')).toHaveLength(1);
  });

  it('laisse le navigateur décrire l’envoi d’un fichier', async () => {
    const appels = fauxServeur({ 'GET /api/csrf': csrf('abc'), 'POST /api/x': [200, { id: 1 }] });
    await appeler('POST', '/api/x', { schema, corps: new FormData() });
    expect(appels[1]?.entetes.has('Content-Type')).toBe(false);
  });
});

describe('erreurs', () => {
  it.each([
    [409, {}, textes.erreurs.conflit],
    [404, {}, textes.erreurs.introuvable],
    [413, {}, textes.erreurs.fichierTropGros],
    [500, {}, textes.erreurs.inattendue],
    [429, { 'Retry-After': '42' }, 'Trop de tentatives. Réessayez dans 42 secondes.'],
    [429, { 'Retry-After': '3600' }, 'Trop de tentatives. Réessayez dans 60 minutes.'],
  ])('explique un refus %i', async (statut, entetes, message) => {
    fauxServeur({ 'GET /api/x': [statut, refus('brut'), entetes as Record<string, string>] });
    expect((await echec(appeler('GET', '/api/x', { schema }))).message).toBe(message);
  });

  it('ne montre jamais un message technique encore inconnu du site', async () => {
    fauxServeur({ 'GET /api/x': [400, refus('JSON parse error: null')] });
    const erreur = await echec(appeler('GET', '/api/x', { schema }));
    expect(erreur.message).toBe(textes.erreurs.inattendue);
  });

  it('garde l’explication du serveur quand un quota est atteint', async () => {
    const message = 'Vous avez déjà 20 demandes en cours';
    fauxServeur({ 'GET /api/x': [429, refus(message), { 'Retry-After': '3600' }] });
    expect((await echec(appeler('GET', '/api/x', { schema }))).message).toBe(message);
  });

  it('réécrit les messages connus et range les erreurs par champ', async () => {
    const champs = [{ field: 'email', message: "L'email n'est pas valide" }];
    fauxServeur({ 'GET /api/x': [400, refus('Cet email est deja utilise', champs)] });
    const erreur = await echec(appeler('GET', '/api/x', { schema }));
    expect(erreur.message).toBe('Un compte existe déjà avec cette adresse e-mail.');
    expect(erreur.champs).toEqual({ email: textes.erreurs.email });
  });

  it('signale la perte de session', async () => {
    const perdue = vi.fn();
    surSessionPerdue(perdue);
    fauxServeur({ 'GET /api/x': [401, refus('Authentification requise')] });
    expect((await echec(appeler('GET', '/api/x', { schema }))).statut).toBe(401);
    expect(perdue).toHaveBeenCalledOnce();
  });

  it('refuse une réponse de forme inattendue', async () => {
    fauxServeur({ 'GET /api/x': [200, { id: 'un' }] });
    const erreur = await echec(appeler('GET', '/api/x', { schema }));
    expect(erreur.message).toBe(textes.erreurs.inattendue);
  });

  it('explique une panne de réseau', async () => {
    vi.stubGlobal('fetch', () => Promise.reject(new TypeError('Failed to fetch')));
    const erreur = await echec(appeler('GET', '/api/x', { schema }));
    expect([erreur.statut, erreur.message]).toEqual([0, textes.erreurs.reseau]);
  });

  it('accepte une réponse sans contenu', async () => {
    fauxServeur({ 'GET /api/x': [204] });
    await expect(appeler('GET', '/api/x', { schema: rien })).resolves.toBeUndefined();
  });
});

describe('session', () => {
  it('demande un cookie à la connexion et ne garde aucun jeton', async () => {
    const appels = fauxServeur({
      'POST /api/auth/connexion': [200, { utilisateur: utilisateur('CLIENT') }],
    });
    const connecte = await connecter('camille@exemple.fr', 'un mot de passe');
    expect(appels[0]?.entetes.get('X-Bahi27-Client')).toBe('web');
    expect(Object.keys(connecte)).not.toContain('jeton');
  });

  it('explique des identifiants incorrects', async () => {
    const brut = 'Email ou mot de passe incorrect';
    fauxServeur({ 'POST /api/auth/connexion': [400, refus(brut)] });
    const erreur = await echec(connecter('a@b.fr', 'x'));
    expect(erreur.message).toBe('L’adresse e-mail ou le mot de passe est incorrect.');
  });

  it('considère un 401 comme un visiteur', async () => {
    fauxServeur({ 'GET /api/auth/session': [401, refus('Non autorise')] });
    await expect(lireSession()).resolves.toBeNull();
  });

  it('demande un nouveau jeton CSRF après une déconnexion', async () => {
    const appels = fauxServeur({
      'GET /api/csrf': csrf('abc'),
      'POST /api/auth/deconnexion': [204],
      'POST /api/x': [200, { id: 1 }],
    });
    await deconnecter();
    await appeler('POST', '/api/x', { schema });
    expect(appels.filter(({ chemin }) => chemin === '/api/csrf')).toHaveLength(2);
  });
});
