import { cleanup, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it } from 'vitest';
import { Logo } from './Logo';

const afficher = (inverse?: boolean) => {
  render(<Logo inverse={inverse} />, { wrapper: MemoryRouter });
  return screen.getByRole('link', { name: 'Coup de Pro, accueil' });
};

afterEach(cleanup);

describe('Logo', () => {
  it('ramène à l’accueil et porte le nom exact, « Pro » mis en avant', () => {
    const lien = afficher();
    expect(lien.getAttribute('href')).toBe('/');
    expect(lien.textContent).toBe('Coup de Pro');
    expect(lien.querySelector('strong')?.textContent).toBe('Pro');
  });

  it('garde une image décorative : le nom du lien suffit aux lecteurs d’écran', () => {
    const image = afficher().querySelector('img');
    expect(image?.getAttribute('alt')).toBe('');
    expect(image?.getAttribute('aria-hidden')).toBe('true');
  });

  it('prend la marque claire sur un fond sombre', () => {
    const lien = afficher(true);
    expect(lien.classList.contains('logo-inverse')).toBe(true);
    expect(lien.querySelector('img')?.getAttribute('src')).toContain('logo-marque-clair');
  });
});
