import { useRef, useState } from 'react';
import type { KeyboardEvent, MouseEvent, RefObject } from 'react';
import { Link, useLocation } from 'react-router-dom';
import type { Utilisateur } from '../api/schemas';
import { useSession } from '../auth/session';
import { textes } from '../textes';
import { Cloche } from './Cloche';
import { Icone } from './Icone';
import { MenuCompte } from './MenuCompte';
import { Navigation } from './Navigation';
import { Recherche } from './Recherche';

const { navigation } = textes;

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
        <path d="M8 24V8h4.4l3.6 6.2L19.6 8H24v16h-4.2v-8.8L16 21.4l-3.8-6.2V24z" />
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
  const { pathname } = useLocation();
  return (
    <div
      id="menu-principal"
      className="menu"
      data-ouvert={ouvert}
      {...useFermeture(ouvert, fermer, bouton)}
    >
      {utilisateur && <Navigation role={utilisateur.role} />}
      {utilisateur && utilisateur.role !== 'ADMIN' && <Cloche />}
      {utilisateur ? <MenuCompte utilisateur={utilisateur} /> : <Visiteur />}
      {estClient(utilisateur) && pathname !== '/demandes/nouvelle' && <Deposer />}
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

/** Bouton principal sur l'accueil et « Mes demandes » ; ailleurs, la page a sa propre action. */
function Deposer() {
  const enAvant = ['/', '/demandes'].includes(useLocation().pathname);
  const apparence = enAvant ? 'bouton-principal' : 'bouton-secondaire';
  return (
    <Link to="/demandes/nouvelle" className={`bouton ${apparence}`}>
      <Icone nom="plus" />
      {navigation.deposer}
    </Link>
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
