import { Link } from 'react-router-dom';
import marque from '../assets/logo-marque.svg';
import marqueClaire from '../assets/logo-marque-clair.svg';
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
      <img src={inverse ? marqueClaire : marque} alt="" width={36} height={36} />
      <span className="logo-nom">
        {nom.slice(0, dernierMot)}
        <strong>{nom.slice(dernierMot)}</strong>
      </span>
    </Link>
  );
}
