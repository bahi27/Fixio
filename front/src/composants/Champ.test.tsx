import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { textes } from '../textes';
import { Champ, ChampMotDePasse } from './Champ';

afterEach(cleanup);

const ouvrir = () =>
  render(
    <form onSubmit={(evenement) => evenement.preventDefault()}>
      <ChampMotDePasse nom="motDePasse" etiquette="Mot de passe" />
      <button type="submit">Envoyer</button>
    </form>,
  );

const champ = () => screen.getByLabelText<HTMLInputElement>('Mot de passe');
const oeil = () => screen.getByRole('button', { name: textes.commun.afficherMotDePasse });

describe('champ obligatoire ou facultatif', () => {
  it('porte une étoile cachée aux lecteurs d’écran et l’état obligatoire', () => {
    const { container } = render(<Champ nom="ville" etiquette="Ville" />);
    const ville = screen.getByLabelText<HTMLInputElement>('Ville');
    expect(ville.required).toBe(true);
    expect(ville.getAttribute('aria-required')).toBe('true');
    expect(container.querySelector('.etoile')?.getAttribute('aria-hidden')).toBe('true');
  });

  it('est marqué « (facultatif) » et sans étoile quand il peut rester vide', () => {
    const { container } = render(<Champ nom="telephone" etiquette="Téléphone" facultatif />);
    expect(screen.getByLabelText<HTMLInputElement>('Téléphone (facultatif)').required).toBe(false);
    expect(container.querySelector('.etoile')).toBeNull();
  });
});

describe('mot de passe avec bouton œil', () => {
  it('masque le mot de passe par défaut, avec un vrai bouton qui ne soumet pas', () => {
    ouvrir();
    expect(champ().type).toBe('password');
    expect(oeil().getAttribute('type')).toBe('button');
    expect(oeil().getAttribute('aria-pressed')).toBe('false');
    expect(oeil().getAttribute('aria-controls')).toBe('motDePasse');
    expect(oeil().tabIndex).toBe(0);
  });

  it('affiche puis masque le mot de passe', () => {
    ouvrir();
    fireEvent.click(oeil());
    expect(champ().type).toBe('text');
    expect(oeil().getAttribute('aria-pressed')).toBe('true');
    fireEvent.click(oeil());
    expect(champ().type).toBe('password');
  });

  it('masque de nouveau le mot de passe à l’envoi du formulaire', () => {
    ouvrir();
    fireEvent.click(oeil());
    fireEvent.submit(champ().form as HTMLFormElement);
    expect(champ().type).toBe('password');
    expect(oeil().getAttribute('aria-pressed')).toBe('false');
  });
});
