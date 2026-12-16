import { useRef, useState } from 'react';
import type { KeyboardEvent, MouseEvent, RefObject } from 'react';
import { Link, useLocation } from 'react-router-dom';
import type { Utilisateur } from '../api/schemas';
import { useSession } from '../auth/session';
import { textes } from '../textes';
import { Cloche } from './Cloche';
import { Icone } from './Icone';
import { Logo } from './Logo';
import { MenuCompte } from './MenuCompte';
import { Navigation } from './Navigation';
import { Recherche } from './Recherche';

const { navigation } = textes;

/** En-tête fixe : logo, puis le menu. Sur un petit écran, le menu se replie. */
export function EnTete() {
  const { data: utilisateur } = useSession();
  const [ouvert, setOuvert] = useState(false);
  const bouton = useRef<HTMLButtonElement>(null);
  const fermer = () => setOuvert(false);
  return (
    <header className="en-tete">
      <div className="largeur en-tete-barre">
        <Logo />
        {utilisateur?.role === 'CLIENT' && <Recherche />}
        <BoutonMenu bouton={bouton} ouvert={ouvert} basculer={() => setOuvert(!ouvert)} />
        <Menu {...{ utilisateur, ouvert, fermer, bouton }} />
      </div>
    </header>
  );
}

/** Visiteur ou client : ceux qui déposent des demandes. */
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
      {estClient(utilisateur) && pathname !== '/demandes/nouvelle' && (
        <Deposer visiteur={!utilisateur} />
      )}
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

/** Principal pour un visiteur, sur l'accueil et « Mes demandes » ; ailleurs, la page a sa propre action. */
function Deposer({ visiteur }: { visiteur: boolean }) {
  const { pathname } = useLocation();
  const enAvant = visiteur || ['/', '/demandes'].includes(pathname);
  const apparence = enAvant ? 'bouton-principal' : 'bouton-secondaire';
  return (
    <Link to="/demandes/nouvelle" className={`bouton ${apparence}`}>
      {navigation.deposer}
    </Link>
  );
}

/** Avant la connexion : ce qu'est le service, puis l'entrée. */
function Visiteur() {
  return (
    <>
      <Link to="/#comment-ca-marche" className="lien-menu lien-presentation">
        {navigation.commentCaMarche}
      </Link>
      <Link to="/#artisans" className="lien-menu lien-presentation">
        {navigation.pourLesArtisans}
      </Link>
      <Link to="/connexion" className="bouton bouton-secondaire">
        {navigation.connexion}
      </Link>
    </>
  );
}
