import type { RouteObject } from 'react-router-dom';
import { Garde } from './auth/Garde';
import { Gabarit } from './composants/Gabarit';
import { Accueil } from './pages/Accueil';
import { AdminAvis } from './pages/AdminAvis';
import { AdminComptes } from './pages/AdminComptes';
import { AdminDemandes } from './pages/AdminDemandes';
import { AdminInvitation } from './pages/AdminInvitation';
import { AdminJournal } from './pages/AdminJournal';
import { AdminMessages } from './pages/AdminMessages';
import { AdminComptesVersement } from './pages/AdminComptesVersement';
import { AdminPaiements } from './pages/AdminPaiements';
import { AdminVersements } from './pages/AdminVersements';
import { AdminMissions } from './pages/AdminMissions';
import { AdminOffres } from './pages/AdminOffres';
import { ArtisansAVerifier } from './pages/ArtisansAVerifier';
import { AdminArtisan } from './pages/AdminArtisan';
import { AdminCompte } from './pages/AdminCompte';
import { AdminPaiement } from './pages/AdminPaiement';
import { OffreArtisan } from './pages/OffreArtisan';
import { OffreClient } from './pages/OffreClient';
import { VersementArtisan } from './pages/VersementArtisan';
import { ConfirmationEmail } from './pages/ConfirmationEmail';
import { Connexion } from './pages/Connexion';
import { DemandeArtisan } from './pages/DemandeArtisan';
import { DemandeClient } from './pages/DemandeClient';
import { DemandesDisponibles } from './pages/DemandesDisponibles';
import { Inscription } from './pages/Inscription';
import { Invitation } from './pages/Invitation';
import { MesDemandes } from './pages/MesDemandes';
import { MesOffres } from './pages/MesOffres';
import { MesPaiements } from './pages/MesPaiements';
import { MesVersements } from './pages/MesVersements';
import { MonCompte } from './pages/MonCompte';
import { MotDePasseOublie } from './pages/MotDePasseOublie';
import { MissionArtisan } from './pages/MissionArtisan';
import { MissionClient } from './pages/MissionClient';
import { MissionsArtisan } from './pages/MissionsArtisan';
import { MissionsClient } from './pages/MissionsClient';
import { Notifications } from './pages/Notifications';
import { NouvelleDemande } from './pages/NouvelleDemande';
import { PageEnErreur } from './pages/PageEnErreur';
import { PageIntrouvable } from './pages/PageIntrouvable';
import { Cgu, Confidentialite, Contact, MentionsLegales } from './pages/PagesLegales';
import { ProfilArtisan } from './pages/ProfilArtisan';
import { Securite } from './pages/Securite';
import { Reinitialisation } from './pages/Reinitialisation';

const client: RouteObject[] = [
  { path: '/demandes', element: <MesDemandes /> },
  { path: '/demandes/:id', element: <DemandeClient /> },
  { path: '/demandes/:id/offres/:offreId', element: <OffreClient /> },
  { path: '/missions', element: <MissionsClient /> },
  { path: '/missions/:id', element: <MissionClient /> },
];

const admin: RouteObject[] = [
  { path: '/admin/artisans', element: <ArtisansAVerifier /> },
  { path: '/admin/artisans/:id', element: <AdminArtisan /> },
  { path: '/admin/invitations', element: <AdminInvitation /> },
  { path: '/admin/comptes', element: <AdminComptes /> },
  { path: '/admin/comptes/:id', element: <AdminCompte /> },
  { path: '/admin/demandes', element: <AdminDemandes /> },
  { path: '/admin/offres', element: <AdminOffres /> },
  { path: '/admin/missions', element: <AdminMissions /> },
  { path: '/admin/journal', element: <AdminJournal /> },
  { path: '/admin/avis', element: <AdminAvis /> },
  { path: '/admin/messages', element: <AdminMessages /> },
  { path: '/admin/paiements', element: <AdminPaiements /> },
  { path: '/admin/paiements/:id', element: <AdminPaiement /> },
  { path: '/admin/versements', element: <AdminVersements /> },
  { path: '/admin/comptes-versement', element: <AdminComptesVersement /> },
];

const artisan: RouteObject[] = [
  { path: '/artisan/profil', element: <ProfilArtisan /> },
  { path: '/artisan/demandes', element: <DemandesDisponibles /> },
  { path: '/artisan/demandes/:id', element: <DemandeArtisan /> },
  { path: '/artisan/offres', element: <MesOffres /> },
  { path: '/artisan/offres/:id', element: <OffreArtisan /> },
  { path: '/artisan/missions', element: <MissionsArtisan /> },
  { path: '/artisan/missions/:id', element: <MissionArtisan /> },
  { path: '/artisan/paiements', element: <MesPaiements /> },
  { path: '/artisan/versements', element: <MesVersements /> },
  { path: '/artisan/versements/:missionId', element: <VersementArtisan /> },
];

/** Liens reçus par e-mail ou par SMS, pages légales et page Sécurité : ouverts à tous. */
const publiques: RouteObject[] = [
  { path: '/mot-de-passe-oublie', element: <MotDePasseOublie /> },
  { path: '/reinitialisation', element: <Reinitialisation /> },
  { path: '/confirmation-email', element: <ConfirmationEmail /> },
  { path: '/invitation', element: <Invitation /> },
  { path: '/cgu', element: <Cgu /> },
  { path: '/confidentialite', element: <Confidentialite /> },
  { path: '/mentions-legales', element: <MentionsLegales /> },
  { path: '/contact', element: <Contact /> },
  { path: '/securite', element: <Securite /> },
];

const compte: RouteObject[] = [
  { path: '/compte', element: <MonCompte /> },
  { path: '/notifications', element: <Notifications /> },
];

export const routes: RouteObject[] = [
  {
    element: <Gabarit />,
    errorElement: <PageEnErreur />,
    children: [
      { path: '/', element: <Accueil /> },
      { path: '/connexion', element: <Connexion /> },
      { path: '/inscription', element: <Inscription /> },
      // Ouverte à tous : le visiteur décrit son problème d'abord, son compte vient à la fin.
      { path: '/demandes/nouvelle', element: <NouvelleDemande /> },
      ...publiques,
      { element: <Garde role={['CLIENT', 'ARTISAN']} />, children: compte },
      { element: <Garde role="CLIENT" />, children: client },
      { element: <Garde role="ARTISAN" />, children: artisan },
      { element: <Garde role="ADMIN" />, children: admin },
      { path: '*', element: <PageIntrouvable /> },
    ],
  },
];
