import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it } from 'vitest';
import { textes } from '../textes';
import { BoiteEtape } from './BoiteEtape';
import { PageDetail } from './PageDetail';
import type { Etape } from './prochaineEtape';
import { HistoriqueSimple, ResumeDetail, SectionDetail } from './SectionDetail';

const { detail: t } = textes;
const VERS_MESSAGES: Etape = {
  titre: 'Écrivez à l’artisan',
  explication: 'Convenez d’une date.',
  bouton: { libelle: 'Écrire', vers: '#messages' },
};

const ouvrir = (adresse = '/missions/4') =>
  render(
    <MemoryRouter initialEntries={[adresse]}>
      <PageDetail
        retour={{ chemin: '/missions', titre: 'Mes missions' }}
        titre="Fuite sous l’évier"
        sousTitre={['Mission', 'Lyon', '15 juin 2030']}
        statut="PLANIFIEE"
      >
        <BoiteEtape etape={VERS_MESSAGES} />
        <ResumeDetail lignes={[['Prix', '120 €']]} actions={<button>Annuler la mission</button>} />
        <SectionDetail id="messages" titre="Messages">
          <p>Aucun message</p>
        </SectionDetail>
        <HistoriqueSimple evenements={[{ date: '2030-06-15T10:00:00Z', quoi: 'Mission créée' }]} />
      </PageDetail>
    </MemoryRouter>,
  );

afterEach(cleanup);

describe('page de détail', () => {
  it('commence par le retour à la liste, un seul h1, le sous-titre et le statut', () => {
    ouvrir();
    const retour = screen.getByRole('link', { name: 'Mes missions' });
    expect(retour.getAttribute('href')).toBe('/missions');
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(screen.getByText('Mission · Lyon · 15 juin 2030')).toBeTruthy();
    expect(screen.getByText(textes.statuts.PLANIFIEE)).toBeTruthy();
    expect(document.title).toBe(`Fuite sous l’évier · Mission | ${textes.commun.marque}`);
  });

  it('garde ses titres dans l’ordre prévu, la prochaine étape en premier', () => {
    ouvrir();
    const titres = screen.getAllByRole('heading', { level: 2, hidden: true });
    expect(titres.map((titre) => titre.textContent)).toEqual([
      t.prochaineEtape,
      t.resume,
      'Messages',
      t.historique,
    ]);
  });

  it('n’a qu’un bouton principal, dans la boîte « Prochaine étape »', () => {
    ouvrir();
    const etape = within(screen.getByRole('region', { name: t.prochaineEtape }));
    expect(etape.getByRole('link', { name: 'Écrire' })).toBeTruthy();
    expect(document.querySelectorAll('.bouton-principal')).toHaveLength(1);
  });

  it('range une action secondaire en bas de sa section', () => {
    ouvrir();
    const resume = screen.getByRole('region', { name: t.resume });
    const annuler = within(resume).getByRole('button', { name: 'Annuler la mission' });
    expect(resume.lastElementChild?.contains(annuler)).toBe(true);
  });

  it('replie l’historique au départ', () => {
    ouvrir();
    expect(screen.getByText('Mission créée').closest('details')?.open).toBe(false);
  });

  it('un lien vers une section y déplace la lecture', () => {
    ouvrir();
    fireEvent.click(screen.getByRole('link', { name: 'Écrire' }));
    expect(document.activeElement?.textContent).toBe('Messages');
  });

  it('une adresse reçue par notification ouvre la page sur la bonne section', () => {
    ouvrir('/missions/4#messages');
    expect(document.activeElement?.textContent).toBe('Messages');
  });
});
