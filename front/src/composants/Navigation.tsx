import { Link, useLocation } from 'react-router-dom';
import type { Role } from '../api/schemas';
import { textes } from '../textes';
import { Icone } from './Icone';
import { SECTIONS, contient } from './sections';
import type { Section } from './sections';

/**
 * Écrans du rôle connecté. La section de la page affichée est signalée, même dans un détail. Sur
 * téléphone, la barre est en bas de l'écran et commence par l'accueil.
 */
export function Navigation({ role }: { role: Role }) {
  const { pathname } = useLocation();
  return (
    <nav className="navigation" aria-label={textes.navigation.principale}>
      <ul>
        {role !== 'ADMIN' && <EntreeAccueil courante={pathname === '/'} />}
        {SECTIONS[role].map((section) => (
          <li key={section.libelle}>
            <Entree section={section} adresse={pathname} />
          </li>
        ))}
      </ul>
    </nav>
  );
}

const EntreeAccueil = ({ courante }: { courante: boolean }) => (
  <li className="entree-accueil">
    <Link to="/" className="lien-menu" aria-current={courante ? 'page' : undefined}>
      <Icone nom="maison" />
      {textes.navigation.accueil}
    </Link>
  </li>
);

function Entree({ section, adresse }: { section: Section; adresse: string }) {
  const { chemin } = section.pages[0];
  const courante = adresse === chemin ? 'page' : contient(section, adresse) || undefined;
  return (
    <Link to={chemin} className="lien-menu" aria-current={courante}>
      <Icone nom={section.icone} />
      {section.libelle}
    </Link>
  );
}
