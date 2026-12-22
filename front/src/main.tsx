import { StrictMode } from 'react';
import { QueryClientProvider } from '@tanstack/react-query';
import { createRoot } from 'react-dom/client';
import { RouterProvider, createBrowserRouter } from 'react-router-dom';
import { surSessionPerdue } from './api/client';
import { CLE_SESSION, creerRequetes } from './api/requetes';
import { routes } from './routes';
import '@fontsource-variable/plus-jakarta-sans/wght.css';
import './styles/tokens.css';
import './styles/base.css';
import './styles/formulaires.css';
import './styles/cartes.css';
import './styles/entete.css';
import './styles/pages.css';
import './styles/accueil.css';
import './styles/detail.css';
import './styles/echanges.css';

const requetes = creerRequetes();
surSessionPerdue(() => requetes.setQueryData(CLE_SESSION, null));

const racine = document.getElementById('racine');
if (!racine) throw new Error('Élément #racine absent de index.html');

createRoot(racine).render(
  <StrictMode>
    <QueryClientProvider client={requetes}>
      <RouterProvider router={createBrowserRouter(routes)} />
    </QueryClientProvider>
  </StrictMode>,
);
