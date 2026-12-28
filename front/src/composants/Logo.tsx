import { Link } from 'react-router-dom';
import { textes } from '../textes';

const nom = textes.commun.marque;
const dernierMot = nom.lastIndexOf(' ') + 1;

/** Logo : la marque et le nom, en lien vers l'accueil. */
export function Logo() {
  return (
    <Link to="/" className="logo" aria-label={textes.commun.versAccueil}>
      <Marque />
      <span className="logo-nom">
        {nom.slice(0, dernierMot)}
        <strong>{nom.slice(dernierMot)}</strong>
      </span>
    </Link>
  );
}

/** Décorative : le nom du lien suffit aux lecteurs d'écran. */
const Marque = () => (
  <img src="/logo-marque.svg" alt="" aria-hidden="true" width={36} height={36} />
);
