import { Link } from 'react-router-dom';
import { textes } from '../textes';
import { LienContact } from './LienContact';
import { Logo } from './Logo';

const { legal } = textes;

const LIENS = [
  ['/cgu', legal.lienCgu],
  ['/confidentialite', legal.lienConfidentialite],
  ['/mentions-legales', legal.mentions],
  ['/contact', legal.contact],
] as const;

export function PiedDePage() {
  return (
    <footer className="pied-de-page">
      <div className="largeur">
        <Logo inverse />
        <p>
          {legal.droits} · <LienContact />
        </p>
        <LiensLegaux />
      </div>
    </footer>
  );
}

const LiensLegaux = () => (
  <nav aria-label={legal.piedDePage}>
    <ul>
      {LIENS.map(([chemin, texte]) => (
        <li key={chemin}>
          <Link to={chemin}>{texte}</Link>
        </li>
      ))}
    </ul>
  </nav>
);
