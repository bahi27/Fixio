import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { Avatar } from './Avatar';
import { MenuDeroulant } from './MenuDeroulant';

afterEach(cleanup);

describe('Avatar', () => {
  it('affiche les initiales sur un fond coloré sans photo', () => {
    const { container } = render(<Avatar nom="Plomberie Rhône Express" />);
    expect(container.textContent).toBe('PR');
    expect(container.querySelector('.avatar')?.className).toMatch(/avatar-teinte-\d/);
  });

  it('affiche la photo quand elle existe, sans texte de remplacement', () => {
    const { container } = render(<Avatar nom="Camille Martin" photo="/api/photos/1" />);
    const image = container.querySelector('img');
    expect(image?.getAttribute('src')).toBe('/api/photos/1');
    expect(image?.getAttribute('alt')).toBe('');
  });
});

describe('MenuDeroulant', () => {
  const ouvrir = () => {
    render(
      <MenuDeroulant libelle="Actions" bouton="…">
        <button role="menuitem">Supprimer</button>
        <button role="menuitem">Signaler</button>
      </MenuDeroulant>,
    );
    const bouton = screen.getByRole('button', { name: 'Actions' });
    fireEvent.click(bouton);
    return bouton;
  };

  it('s’ouvre sur la première entrée et se parcourt avec les flèches', () => {
    const bouton = ouvrir();
    expect(bouton.getAttribute('aria-expanded')).toBe('true');
    expect(document.activeElement?.textContent).toBe('Supprimer');
    fireEvent.keyDown(document.activeElement as Element, { key: 'ArrowDown' });
    expect(document.activeElement?.textContent).toBe('Signaler');
    fireEvent.keyDown(document.activeElement as Element, { key: 'ArrowDown' });
    expect(document.activeElement?.textContent).toBe('Supprimer');
  });

  it('se referme avec Échap et rend le focus au bouton', () => {
    const bouton = ouvrir();
    fireEvent.keyDown(document.activeElement as Element, { key: 'Escape' });
    expect(bouton.getAttribute('aria-expanded')).toBe('false');
    expect(document.activeElement).toBe(bouton);
  });
});
