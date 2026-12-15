import { Link } from 'react-router-dom';
import { textes } from '../textes';
import { Logo } from './Logo';

const { legal } = textes;

const LIENS = [
  ['/cgu', legal.cgu],
  ['/confidentialite', legal.confidentialite],
  ['/mentions-legales', legal.mentions],
] as const;

export function PiedDePage() {
  return (
    <footer className="pied-de-page">
      <div className="largeur">
        <Logo inverse />
        <nav aria-label={legal.piedDePage}>
          <ul>
            {LIENS.map(([chemin, texte]) => (
              <li key={chemin}>
                <Link to={chemin}>{texte}</Link>
              </li>
            ))}
          </ul>
        </nav>
      </div>
    </footer>
  );
}
