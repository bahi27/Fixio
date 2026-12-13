import type { RouteObject } from 'react-router-dom';
import { Garde } from './auth/Garde';
import { Gabarit } from './composants/Gabarit';
import { Accueil } from './pages/Accueil';
import { ArtisansAVerifier } from './pages/ArtisansAVerifier';
import { Connexion } from './pages/Connexion';
import { DemandeArtisan } from './pages/DemandeArtisan';
import { DemandeClient } from './pages/DemandeClient';
import { DemandesDisponibles } from './pages/DemandesDisponibles';
import { Inscription } from './pages/Inscription';
import { MesDemandes } from './pages/MesDemandes';
import { MesOffres } from './pages/MesOffres';
import { MissionArtisan } from './pages/MissionArtisan';
import { MissionClient } from './pages/MissionClient';
import { MissionsArtisan } from './pages/MissionsArtisan';
import { MissionsClient } from './pages/MissionsClient';
import { NouvelleDemande } from './pages/NouvelleDemande';
import { PageEnErreur } from './pages/PageEnErreur';
import { PageIntrouvable } from './pages/PageIntrouvable';
import { ProfilArtisan } from './pages/ProfilArtisan';
import { Recherche } from './pages/Recherche';

const client: RouteObject[] = [
  { path: '/demandes', element: <MesDemandes /> },
  { path: '/demandes/nouvelle', element: <NouvelleDemande /> },
  { path: '/demandes/:id', element: <DemandeClient /> },
  { path: '/missions', element: <MissionsClient /> },
  { path: '/missions/:id', element: <MissionClient /> },
];

const artisan: RouteObject[] = [
  { path: '/artisan/profil', element: <ProfilArtisan /> },
  { path: '/artisan/demandes', element: <DemandesDisponibles /> },
  { path: '/artisan/demandes/:id', element: <DemandeArtisan /> },
  { path: '/artisan/offres', element: <MesOffres /> },
  { path: '/artisan/missions', element: <MissionsArtisan /> },
  { path: '/artisan/missions/:id', element: <MissionArtisan /> },
];

export const routes: RouteObject[] = [
  {
    element: <Gabarit />,
    errorElement: <PageEnErreur />,
    children: [
      { path: '/', element: <Accueil /> },
      { path: '/connexion', element: <Connexion /> },
      { path: '/inscription', element: <Inscription /> },
      { path: '/recherche', element: <Recherche /> },
      { element: <Garde role="CLIENT" />, children: client },
      { element: <Garde role="ARTISAN" />, children: artisan },
      {
        element: <Garde role="ADMIN" />,
        children: [{ path: '/admin/artisans', element: <ArtisansAVerifier /> }],
      },
      { path: '*', element: <PageIntrouvable /> },
    ],
  },
];
