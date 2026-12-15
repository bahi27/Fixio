import { act, cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { choisirEcran } from '../tests/site';
import { textes } from '../textes';
import { LienSection } from './LienSection';
import { CorpsDetail, PageDetail } from './PageDetail';

const { detail: t } = textes;

const ouvrir = (adresse = '/missions/4') =>
  render(
    <MemoryRouter initialEntries={[adresse]}>
      <PageDetail
        titre="Mission : fuite sous l’évier"
        parents={[{ chemin: '/missions', titre: 'Mes missions' }]}
        statut="PLANIFIEE"
      >
        <CorpsDetail
          reperes={[['Prix', '120 €']]}
          etape="L’artisan intervient demain."
          action={<LienSection section="messages" texte="Écrire" />}
          autresActions={<button type="button">Changer la date</button>}
          sections={[
            { id: 'resume', titre: 'Résumé', contenu: <p>Contenu du résumé</p> },
            { id: 'messages', titre: 'Messages', contenu: <p>Contenu des messages</p> },
          ]}
          zoneSensible={<button type="button">Annuler</button>}
        />
      </PageDetail>
    </MemoryRouter>,
  );

const affiche = (texte: string) => !screen.getByText(texte).closest('[hidden]');

beforeEach(() => choisirEcran(true));
afterEach(cleanup);

describe('en-tête d’une page de détail', () => {
  it('donne un seul h1, le titre de l’onglet, le statut et le chemin vers la liste', () => {
    ouvrir();
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(document.title).toBe(`Mission : fuite sous l’évier | ${textes.commun.marque}`);
    expect(screen.getByText(textes.statuts.PLANIFIEE)).toBeTruthy();
    const filAriane = within(screen.getByRole('navigation', { name: t.filAriane }));
    expect(filAriane.getByRole('link', { name: 'Mes missions' })).toBeTruthy();
    expect(screen.getByRole('link', { name: t.retourListe }).getAttribute('href')).toBe(
      '/missions',
    );
  });

  it('dit la prochaine étape et n’a qu’une action principale', () => {
    ouvrir();
    const etape = within(screen.getByRole('region', { name: t.prochaineEtape }));
    expect(etape.getByText('L’artisan intervient demain.')).toBeTruthy();
    expect(document.querySelectorAll('.bouton-principal')).toHaveLength(1);
    expect(etape.getByText(t.autresActions)).toBeTruthy();
    const zone = within(screen.getByRole('region', { name: t.zoneSensible }));
    expect(zone.getByRole('button', { name: 'Annuler' })).toBeTruthy();
  });

  it('referme le menu des autres actions quand la personne passe à autre chose', () => {
    ouvrir();
    const menu = screen.getByText(t.autresActions).closest('details');
    if (!menu) throw new Error('Menu absent');
    menu.open = true;
    act(() => screen.getByRole('button', { name: 'Changer la date' }).focus());
    expect(menu.open).toBe(true);
    act(() => screen.getByRole('link', { name: 'Écrire' }).focus());
    expect(menu.open).toBe(false);
  });
});

describe('sections d’une page de détail', () => {
  it('grand écran : un menu montre une seule section à la fois', () => {
    ouvrir();
    expect(affiche('Contenu du résumé')).toBe(true);
    expect(affiche('Contenu des messages')).toBe(false);
    const menu = within(screen.getByRole('navigation', { name: t.sections }));
    fireEvent.click(menu.getByRole('link', { name: 'Messages' }));
    expect(affiche('Contenu du résumé')).toBe(false);
    expect(affiche('Contenu des messages')).toBe(true);
    expect(document.activeElement?.textContent).toBe('Messages');
  });

  it('petit écran : des sections repliables, la première ouverte', () => {
    choisirEcran(false);
    ouvrir();
    const messages = screen.getByRole('button', { name: 'Messages' });
    expect(affiche('Contenu du résumé')).toBe(true);
    expect(messages.getAttribute('aria-expanded')).toBe('false');
    fireEvent.click(messages);
    expect(affiche('Contenu des messages')).toBe(true);
    expect(affiche('Contenu du résumé')).toBe(true);
  });

  it('petit écran : un lien rouvre une section repliée', () => {
    choisirEcran(false);
    ouvrir('/missions/4#messages');
    fireEvent.click(screen.getByRole('button', { name: 'Messages' }));
    expect(affiche('Contenu des messages')).toBe(false);
    fireEvent.click(screen.getByRole('link', { name: 'Écrire' }));
    expect(affiche('Contenu des messages')).toBe(true);
  });
});
