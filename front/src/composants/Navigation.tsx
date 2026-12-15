import { Link, useLocation } from 'react-router-dom';
import type { Role } from '../api/schemas';
import { textes } from '../textes';
import { Icone } from './Icone';
import { SECTIONS, contient } from './sections';
import type { Section } from './sections';

/** Écrans du rôle connecté. La section de la page affichée est signalée, même dans un détail. */
export function Navigation({ role }: { role: Role }) {
  const { pathname } = useLocation();
  return (
    <nav aria-label={textes.navigation.principale}>
      <ul>
        {SECTIONS[role].map((section) => (
          <li key={section.libelle}>
            <Entree section={section} adresse={pathname} />
          </li>
        ))}
      </ul>
    </nav>
  );
}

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
