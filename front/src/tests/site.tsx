import { QueryClientProvider } from '@tanstack/react-query';
import { render } from '@testing-library/react';
import { RouterProvider, createMemoryRouter } from 'react-router-dom';
import { surSessionPerdue } from '../api/client';
import { CLE_SESSION, creerRequetes } from '../api/requetes';
import { routes } from '../routes';

// jsdom ne sait pas ouvrir une fenêtre <dialog>. Le vrai comportement est vérifié par Playwright.
HTMLDialogElement.prototype.showModal = function () {
  this.open = true;
};
HTMLDialogElement.prototype.close = function () {
  this.open = false;
};

/** Ouvre le vrai site, avec ses routes et ses gardes, à l'adresse donnée. */
export function ouvrirSite(adresse: string) {
  const requetes = creerRequetes();
  surSessionPerdue(() => requetes.setQueryData(CLE_SESSION, null));
  const routeur = createMemoryRouter(routes, { initialEntries: [adresse] });
  render(
    <QueryClientProvider client={requetes}>
      <RouterProvider router={routeur} />
    </QueryClientProvider>,
  );
  return routeur;
}
