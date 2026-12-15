import { useRef, useState } from 'react';
import type { KeyboardEvent, MouseEvent, RefObject } from 'react';
import { useMutation } from '@tanstack/react-query';
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom';
import type { Role, Utilisateur } from '../api/schemas';
import { useActionsSession, useSession } from '../auth/session';
import { textes } from '../textes';
import { Bouton } from './Bouton';
import { Cloche } from './Cloche';
import { Icone } from './Icone';
import type { NomIcone } from './Icone';
import { Recherche } from './Recherche';

const { navigation } = textes;

type Lien = [chemin: string, libelle: string, icone: NomIcone];

const LIENS: Record<Role, Lien[]> = {
  CLIENT: [
    ['/demandes', navigation.mesDemandes, 'demandes'],
    ['/missions', navigation.mesMissions, 'missions'],
  ],
  ARTISAN: [
    ['/artisan/demandes', navigation.demandesDisponibles, 'demandes'],
    ['/artisan/offres', navigation.mesOffres, 'offres'],
    ['/artisan/missions', navigation.mesMissions, 'missions'],
    ['/artisan/paiements', navigation.paiements, 'carte'],
    ['/artisan/versements', navigation.versements, 'boite'],
    ['/artisan/profil', navigation.monProfil, 'profil'],
  ],
  ADMIN: [
    ['/admin/artisans', navigation.verification, 'verifie'],
    ['/admin/comptes', navigation.comptes, 'profil'],
    ['/admin/demandes', navigation.moderation, 'demandes'],
    ['/admin/offres', navigation.offres, 'offres'],
    ['/admin/missions', navigation.missions, 'missions'],
    ['/admin/paiements', navigation.paiements, 'carte'],
    ['/admin/versements', navigation.versements, 'fleche'],
    ['/admin/comptes-versement', navigation.comptesVersement, 'cadenas'],
    ['/admin/avis', navigation.avis, 'etoile'],
    ['/admin/messages', navigation.messagesSignales, 'drapeau'],
    ['/admin/journal', navigation.journal, 'boite'],
  ],
};

/** En-tête fixe : logo, recherche, compte. Sur un petit écran, le menu se replie. */
export function EnTete() {
  const { data: utilisateur } = useSession();
  const { pathname } = useLocation();
  const [ouvert, setOuvert] = useState(false);
  const bouton = useRef<HTMLButtonElement>(null);
  const fermer = () => setOuvert(false);
  return (
    <header className="en-tete">
      <div className="largeur en-tete-barre">
        <Logo />
        {estClient(utilisateur) && pathname !== '/' && <Recherche />}
        <BoutonMenu bouton={bouton} ouvert={ouvert} basculer={() => setOuvert(!ouvert)} />
        <Menu {...{ utilisateur, ouvert, fermer, bouton }} />
      </div>
    </header>
  );
}

/** Visiteur ou client : ceux qui cherchent un artisan. */
const estClient = (utilisateur: Utilisateur | null | undefined) =>
  !utilisateur || utilisateur.role === 'CLIENT';

interface Bascule {
  bouton: RefObject<HTMLButtonElement>;
  ouvert: boolean;
  basculer: () => void;
}

function BoutonMenu({ bouton, ouvert, basculer }: Bascule) {
  return (
    <button
      ref={bouton}
      type="button"
      className="bouton bouton-discret bouton-menu"
      aria-expanded={ouvert}
      aria-controls="menu-principal"
      onClick={basculer}
    >
      <Icone nom={ouvert ? 'fermer' : 'menu'} />
      {navigation.menu}
    </button>
  );
}

function Logo() {
  return (
    <Link to="/" className="marque">
      <svg className="marque-symbole" viewBox="0 0 32 32" aria-hidden="true" focusable="false">
        <rect width="32" height="32" rx="8" />
        <path d="M11 7h12v4h-8v4h7v4h-7v7h-4z" />
      </svg>
      {textes.commun.marque}
    </Link>
  );
}

interface Volet {
  utilisateur: Utilisateur | null | undefined;
  ouvert: boolean;
  fermer: () => void;
  bouton: RefObject<HTMLButtonElement>;
}

function Menu({ utilisateur, ouvert, fermer, bouton }: Volet) {
  return (
    <div
      id="menu-principal"
      className="menu"
      data-ouvert={ouvert}
      {...useFermeture(ouvert, fermer, bouton)}
    >
      {utilisateur && <Navigation liens={LIENS[utilisateur.role]} />}
      {utilisateur && utilisateur.role !== 'ADMIN' && <Cloche />}
      {utilisateur ? <Compte utilisateur={utilisateur} /> : <Visiteur />}
      {estClient(utilisateur) && <Deposer />}
    </div>
  );
}

/** Un lien choisi ou la touche Échap referment le menu replié. */
function useFermeture(ouvert: boolean, fermer: () => void, bouton: Volet['bouton']) {
  return {
    onClick: (evenement: MouseEvent) => {
      if ((evenement.target as Element).closest('a')) fermer();
    },
    onKeyDown: (evenement: KeyboardEvent) => {
      if (evenement.key !== 'Escape' || !ouvert) return;
      fermer();
      bouton.current?.focus();
    },
  };
}

function Deposer() {
  return (
    <Link to="/demandes/nouvelle" className="bouton bouton-principal">
      <Icone nom="plus" />
      {navigation.deposer}
    </Link>
  );
}

function Navigation({ liens }: { liens: Lien[] }) {
  return (
    <nav aria-label={navigation.principale}>
      <ul>
        {liens.map(([chemin, libelle, icone]) => (
          <li key={chemin}>
            <NavLink to={chemin} className="lien-menu">
              <Icone nom={icone} />
              {libelle}
            </NavLink>
          </li>
        ))}
      </ul>
    </nav>
  );
}

function Visiteur() {
  return (
    <Link to="/connexion" className="lien-menu">
      <Icone nom="utilisateur" />
      {navigation.connexion}
    </Link>
  );
}

function Compte({ utilisateur }: { utilisateur: Utilisateur }) {
  const { fermer } = useActionsSession();
  const naviguer = useNavigate();
  const sortie = useMutation({
    mutationFn: () => fermer(() => naviguer('/', { flushSync: true })),
  });
  return (
    <div className="compte">
      <NomCompte utilisateur={utilisateur} />
      <Bouton apparence="discret" enCours={sortie.isPending} onClick={() => sortie.mutate()}>
        <Icone nom="sortie" />
        {navigation.deconnexion}
      </Bouton>
      {sortie.isError && <span role="alert">{textes.erreurs.reseau}</span>}
    </div>
  );
}

/** Client et artisan gèrent leur compte (données, suppression) depuis leur nom. */
function NomCompte({ utilisateur }: { utilisateur: Utilisateur }) {
  const contenu = (
    <>
      <Icone nom="utilisateur" />
      {navigation.connecteEnTantQue(utilisateur.prenom)}
    </>
  );
  if (utilisateur.role === 'ADMIN') return <span className="compte-nom">{contenu}</span>;
  return (
    <NavLink to="/compte" className="compte-nom lien-menu" title={navigation.monCompte}>
      {contenu}
    </NavLink>
  );
}
