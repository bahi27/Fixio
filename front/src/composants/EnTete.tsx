import { Link } from 'react-router-dom';
import { useSession } from '../auth/session';
import { textes } from '../textes';
import { Cloche } from './Cloche';
import { Logo } from './Logo';
import { MenuCompte } from './MenuCompte';
import { Navigation } from './Navigation';

const { navigation } = textes;

/**
 * En-tête fixe : logo, entrées du rôle, cloche et visage. Sur téléphone, les entrées passent dans
 * une barre fixée en bas de l'écran (styles/entete.css), le reste reste en haut.
 */
export function EnTete() {
  const { data: utilisateur } = useSession();
  return (
    <header className="en-tete">
      <div className="largeur en-tete-barre">
        <Logo />
        {utilisateur ? (
          <>
            <Navigation role={utilisateur.role} />
            {utilisateur.role !== 'ADMIN' && <Cloche />}
            <MenuCompte utilisateur={utilisateur} />
          </>
        ) : (
          <Visiteur />
        )}
      </div>
    </header>
  );
}

/** Avant la connexion : ce qu'est le service, puis l'entrée. */
function Visiteur() {
  return (
    <nav className="menu-visiteur" aria-label={navigation.principale}>
      <Link to="/#comment-ca-marche" className="lien-menu lien-presentation">
        {navigation.commentCaMarche}
      </Link>
      <Link to="/#artisans" className="lien-menu lien-presentation">
        {navigation.pourLesArtisans}
      </Link>
      <Link to="/connexion" className="bouton bouton-secondaire bouton-compact">
        {navigation.connexion}
      </Link>
    </nav>
  );
}
