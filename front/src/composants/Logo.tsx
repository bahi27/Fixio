import { Link } from 'react-router-dom';
import { textes } from '../textes';

const nom = textes.commun.marque;
const dernierMot = nom.lastIndexOf(' ') + 1;

/** Logo : la marque et le nom, en lien vers l'accueil. `inverse` pour un fond sombre. */
export function Logo({ inverse = false }: { inverse?: boolean }) {
  return (
    <Link
      to="/"
      className={inverse ? 'logo logo-inverse' : 'logo'}
      aria-label={textes.commun.versAccueil}
    >
      <Marque fichier={inverse ? '/logo-marque-clair.svg' : '/logo-marque.svg'} />
      <span className="logo-nom">
        {nom.slice(0, dernierMot)}
        <strong>{nom.slice(dernierMot)}</strong>
      </span>
    </Link>
  );
}

/** Décorative : le nom du lien suffit aux lecteurs d'écran. */
const Marque = ({ fichier }: { fichier: string }) => (
  <img src={fichier} alt="" aria-hidden="true" width={36} height={36} />
);
