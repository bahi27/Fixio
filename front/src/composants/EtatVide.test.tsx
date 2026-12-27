import { cleanup, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it } from 'vitest';
import { EtatVide } from './Liste';
import { LienVers } from './SuiteListeVide';

afterEach(cleanup);

describe('EtatVide', () => {
  it('montre l’illustration décorative, une phrase et un seul bouton', () => {
    const { container } = render(
      <EtatVide texte="Aucune demande pour l’instant.">
        <LienVers chemin="/demandes/nouvelle" texte="Déposer une demande" />
      </EtatVide>,
      { wrapper: MemoryRouter },
    );
    const image = container.querySelector('img');
    expect(image?.getAttribute('src')).toBe('/illustrations/liste-vide.svg');
    expect(image?.getAttribute('alt')).toBe('');
    expect(screen.queryByRole('img')).toBeNull();
    expect(screen.getByText('Aucune demande pour l’instant.')).toBeTruthy();
    expect(screen.getAllByRole('link')).toHaveLength(1);
  });
});
