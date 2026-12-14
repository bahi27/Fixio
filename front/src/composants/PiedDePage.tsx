import { Link } from 'react-router-dom';
import { textes } from '../textes';

const { legal } = textes;

export function PiedDePage() {
  return (
    <footer className="pied-de-page">
      <nav aria-label={legal.piedDePage} className="largeur">
        <ul>
          <li>
            <Link to="/cgu">{legal.cgu}</Link>
          </li>
          <li>
            <Link to="/confidentialite">{legal.confidentialite}</Link>
          </li>
          <li>
            <Link to="/mentions-legales">{legal.mentions}</Link>
          </li>
        </ul>
      </nav>
    </footer>
  );
}
