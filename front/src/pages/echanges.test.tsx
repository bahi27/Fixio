import { cleanup, fireEvent, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { oublierJetonCsrf } from '../api/client';
import type { Notification } from '../api/schemas';
import { formaterNote } from '../composants/Note';
import { fauxServeur, pageDe, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { textes } from '../textes';
import { lienDe } from './Notifications';

const SESSION = 'GET /api/auth/session';
const CSRF: [number, unknown] = [200, { jetonCsrf: 'jeton' }];
const NON_LUES = 'GET /api/utilisateurs/moi/notifications/non-lues';
const date = '2030-06-15T10:00:00Z';
const { avis: ta, conversation: tc, notifications: tn, monCompte } = textes;
const connecte = (role: 'CLIENT' | 'ARTISAN'): [number, unknown] => [
  200,
  { utilisateur: utilisateur(role) },
];

beforeEach(oublierJetonCsrf);
afterEach(cleanup);

const mission = (statut: string) => ({
  mission: {
    id: 4,
    statut,
    prixFinalCentimes: 12000,
    ville: 'Lyon',
    datePlanifiee: date,
    dateDebut: null,
    dateFin: null,
    creeLe: date,
  },
  titreDemande: 'Fuite',
  adresse: null,
  artisanNomAffichage: 'Plomberie Haute',
  artisanTelephone: null,
});

const message = (id: number, deMoi: boolean, contenu: string) => ({
  id,
  deMoi,
  contenu,
  creeLe: date,
  masque: false,
  signaleParMoi: false,
});

const ECRIRE = tc.ecrireA('Plomberie Haute');

const SANS_PAIEMENT: [number, unknown] = [
  200,
  { enLigne: false, paiement: null, versement: null, compteArtisanActif: false },
];

describe('mission du client', () => {
  it('terminée : propose l’avis et laisse la conversation en lecture', async () => {
    const appels = fauxServeur({
      [SESSION]: connecte('CLIENT'),
      [NON_LUES]: [200, { nombre: 0 }],
      'GET /api/csrf': CSRF,
      'GET /api/clients/moi/missions/4': [200, mission('TERMINEE')],
      'GET /api/clients/moi/missions/4/avis': [200, { avis: null }],
      'GET /api/clients/moi/missions/4/paiement': SANS_PAIEMENT,
      'GET /api/clients/moi/missions/4/messages?page=0': [200, pageDe()],
      'POST /api/clients/moi/missions/4/avis': [
        201,
        { id: 1, note: 4, commentaire: 'Soigné', creeLe: date },
      ],
    });
    ouvrirSite('/missions/4#avis');
    fireEvent.change(await screen.findByLabelText(ta.champNote), { target: { value: '4' } });
    fireEvent.change(screen.getByLabelText(/Commentaire/), { target: { value: 'Soigné' } });
    fireEvent.click(screen.getByRole('button', { name: ta.envoyer }));
    await waitFor(() => expect(appels.at(-1)?.methode).not.toBe('GET'));
    const depot = appels.find((appel) => appel.methode === 'POST');
    expect(depot?.corps).toEqual({ note: 4, commentaire: 'Soigné' });
    expect(screen.getByText(tc.close)).toBeTruthy();
  });

  it('planifiée : les messages vont du plus ancien au plus récent et le formulaire se vide', async () => {
    const appels = fauxServeur({
      [SESSION]: connecte('CLIENT'),
      [NON_LUES]: [200, { nombre: 2 }],
      'GET /api/csrf': CSRF,
      'GET /api/clients/moi/missions/4': [200, mission('PLANIFIEE')],
      'GET /api/clients/moi/missions/4/paiement': SANS_PAIEMENT,
      'GET /api/clients/moi/missions/4/messages?page=0': [
        200,
        pageDe(message(2, true, 'Second'), message(1, false, 'Premier')),
      ],
      'POST /api/clients/moi/missions/4/messages': [201, message(3, true, 'Merci')],
    });
    ouvrirSite('/missions/4#messages');
    await screen.findByText('Premier');
    const textesFil = [...document.querySelectorAll('.fil-messages .bulle')].map(
      (element) => element.textContent,
    );
    expect(textesFil).toEqual(['Plomberie Haute : Premier', 'Vous : Second']);
    expect(screen.getByRole('link', { name: /^Notifications\s*\(2 non lues\)$/ })).toBeTruthy();
    const champ = screen.getByLabelText(ECRIRE) as HTMLTextAreaElement;
    fireEvent.change(champ, { target: { value: 'Merci' } });
    fireEvent.click(screen.getByRole('button', { name: tc.envoyer }));
    await waitFor(() =>
      expect((screen.getByLabelText(ECRIRE) as HTMLTextAreaElement).value).toBe(''),
    );
    expect(appels.find((appel) => appel.methode === 'POST')?.corps).toEqual({ contenu: 'Merci' });
  });

  it('on supprime son message après confirmation ; un message supprimé n’a plus de texte', async () => {
    const supprime = { ...message(1, false, ''), contenu: null, supprime: true };
    const appels = fauxServeur({
      [SESSION]: connecte('CLIENT'),
      [NON_LUES]: [200, { nombre: 0 }],
      'GET /api/csrf': CSRF,
      'GET /api/clients/moi/missions/4': [200, mission('TERMINEE')],
      'GET /api/clients/moi/missions/4/avis': [200, { avis: null }],
      'GET /api/clients/moi/missions/4/paiement': SANS_PAIEMENT,
      'GET /api/clients/moi/missions/4/messages?page=0': [
        200,
        pageDe(message(2, true, 'Le mien'), supprime),
      ],
      'DELETE /api/clients/moi/missions/4/messages/2': [200, { ...supprime, id: 2, deMoi: true }],
    });
    ouvrirSite('/missions/4#messages');
    expect(await screen.findByText(tc.supprime)).toBeTruthy();
    const menus = screen.getAllByRole('button', { name: /^Actions sur le message/ });
    expect(menus).toHaveLength(1);
    fireEvent.click(menus[0] as HTMLElement);
    fireEvent.click(screen.getByRole('menuitem', { name: tc.supprimer }));
    fireEvent.click(await screen.findByRole('button', { name: tc.supprimer }));
    await waitFor(() => expect(appels.some((appel) => appel.methode === 'DELETE')).toBe(true));
  });
});

describe('rendez-vous du client', () => {
  const ADRESSE = { rue: '12 rue Garibaldi', codePostal: '69003', ville: 'Lyon', pays: 'FR' };
  const ouvrir = (detail: object, messages = pageDe()) => {
    fauxServeur({
      [SESSION]: connecte('CLIENT'),
      [NON_LUES]: [200, { nombre: 0 }],
      'GET /api/clients/moi/missions/4': [200, detail],
      'GET /api/clients/moi/missions/4/paiement': SANS_PAIEMENT,
      'GET /api/clients/moi/missions/4/messages?page=0': [200, messages],
    });
    ouvrirSite('/missions/4');
  };

  it('le titre dit qui passe et quand ; l’étape franchie est marquée', async () => {
    ouvrir(mission('PLANIFIEE'));
    expect(await screen.findByRole('heading', { level: 1, name: /^Plomberie Haute passe / }));
    expect(screen.getByText('Pour « Fuite »')).toBeTruthy();
    const avancement = await screen.findByRole('list', { name: textes.missions.avancement });
    expect(avancement.querySelector('[aria-current="step"]')?.textContent).toMatch(/^Rendez-vous/);
  });

  it('avec le numéro envoyé par le serveur, un lien appelle l’artisan et le numéro reste lisible', async () => {
    ouvrir({ ...mission('PLANIFIEE'), adresse: ADRESSE, artisanTelephone: '06 12 34 56 78' });
    const appel = await screen.findByRole('link', { name: 'Appeler Plomberie Haute' });
    expect(appel.getAttribute('href')).toBe('tel:0612345678');
    expect(screen.getByText('06 12 34 56 78')).toBeTruthy();
    expect(screen.getByText('12 rue Garibaldi')).toBeTruthy();
  });

  it('sans numéro, il n’y a pas de bouton pour appeler', async () => {
    ouvrir({ ...mission('PLANIFIEE'), adresse: ADRESSE, artisanTelephone: null });
    await screen.findByText('12 rue Garibaldi');
    expect(screen.queryByRole('link', { name: /^Appeler/ })).toBeNull();
  });

  it('le menu « … » d’un message s’ouvre et se parcourt au clavier', async () => {
    ouvrir(mission('PLANIFIEE'), pageDe(message(1, false, 'Bonjour')));
    const bouton = await screen.findByRole('button', { name: /^Actions sur le message/ });
    fireEvent.click(bouton);
    const signaler = screen.getByRole('menuitem', { name: tc.signaler });
    await waitFor(() => expect(document.activeElement).toBe(signaler));
    fireEvent.keyDown(signaler, { key: 'Escape' });
    expect(document.activeElement).toBe(bouton);
    expect(bouton.getAttribute('aria-expanded')).toBe('false');
  });

  it('un message vide n’est pas envoyé et le champ ne porte aucune mention « obligatoire »', async () => {
    const appels = fauxServeur({
      [SESSION]: connecte('CLIENT'),
      [NON_LUES]: [200, { nombre: 0 }],
      'GET /api/clients/moi/missions/4': [200, mission('PLANIFIEE')],
      'GET /api/clients/moi/missions/4/paiement': SANS_PAIEMENT,
      'GET /api/clients/moi/missions/4/messages?page=0': [200, pageDe()],
    });
    ouvrirSite('/missions/4');
    fireEvent.click(await screen.findByRole('button', { name: tc.envoyer }));
    expect(screen.queryByText(textes.commun.champObligatoire)).toBeNull();
    expect(appels.some((appel) => appel.methode === 'POST')).toBe(false);
  });
});

describe('notifications', () => {
  const notification = (type: Notification['type']): Notification => ({
    id: 1,
    type,
    cibleId: 7,
    creeLe: date,
    lue: false,
    nom: null,
    prixCentimes: null,
    titre: null,
    extrait: null,
    date: null,
  });

  it('mène chaque participant vers ses propres pages', () => {
    expect(lienDe(notification('NOUVELLE_DEMANDE'), 'ARTISAN')).toBe('/artisan/demandes/7');
    expect(lienDe(notification('NOUVELLE_OFFRE'), 'CLIENT')).toBe('/demandes/7#offres');
    expect(lienDe(notification('NOUVEAU_MESSAGE'), 'CLIENT')).toBe('/missions/7#messages');
    expect(lienDe(notification('NOUVEAU_MESSAGE'), 'ARTISAN')).toBe('/artisan/missions/7#messages');
    expect(lienDe(notification('NOUVEL_AVIS'), 'ARTISAN')).toBe('/artisan/profil');
  });

  it('liste les notifications et marque une notification comme lue', async () => {
    const appels = fauxServeur({
      [SESSION]: connecte('ARTISAN'),
      [NON_LUES]: [200, { nombre: 1 }],
      'GET /api/csrf': CSRF,
      'GET /api/utilisateurs/moi/notifications?page=0': [
        200,
        pageDe(notification('OFFRE_ACCEPTEE')),
      ],
      'POST /api/utilisateurs/moi/notifications/1/lue': [
        200,
        { ...notification('OFFRE_ACCEPTEE'), lue: true },
      ],
    });
    ouvrirSite('/notifications');
    const lien = await screen.findByRole('link', { name: new RegExp(tn.phrases.acceptee) });
    expect(lien.getAttribute('href')).toBe('/artisan/missions/7');
    fireEvent.click(lien);
    await waitFor(() => expect(appels.some((appel) => appel.methode === 'POST')).toBe(true));
  });

  it('enregistre les e-mails choisis, une case décochée valant non', async () => {
    const appels = fauxServeur({
      [SESSION]: connecte('CLIENT'),
      [NON_LUES]: [200, { nombre: 0 }],
      'GET /api/csrf': CSRF,
      'GET /api/utilisateurs/moi': [200, { ...utilisateur('CLIENT'), emailConfirme: true }],
      'GET /api/utilisateurs/moi/preferences-notification': [
        200,
        { offres: true, messages: true, missions: true },
      ],
      'PUT /api/utilisateurs/moi/preferences-notification': [
        200,
        { offres: true, messages: false, missions: true },
      ],
    });
    ouvrirSite('/compte');
    fireEvent.click(await screen.findByLabelText(monCompte.emailsMessages));
    fireEvent.click(screen.getByRole('button', { name: monCompte.enregistrer }));
    await waitFor(() => expect(appels.some((appel) => appel.methode === 'PUT')).toBe(true));
    const choix = appels.find((appel) => appel.methode === 'PUT')?.corps;
    expect(choix).toEqual({ offres: true, messages: false, missions: true });
  });
});

describe('note', () => {
  it('s’écrit à la française avec une décimale', () => {
    expect(formaterNote(4.5)).toBe('4,5');
    expect(formaterNote(4)).toBe('4,0');
  });
});
