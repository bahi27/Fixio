import type { ReactNode } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { textes } from '../textes';
import { Page } from './Page';
import { SECTIONS } from './sections';
import type { Section } from './sections';

const TOUTES = Object.values(SECTIONS).flat();

/** Page décrite dans `sections.ts` : son titre, sa description et les onglets de sa section. */
export function PageDeSection({ children }: { children: ReactNode }) {
  const { pathname } = useLocation();
  const section = TOUTES.find(({ pages }) => pages.some(({ chemin }) => chemin === pathname));
  const page = section?.pages.find(({ chemin }) => chemin === pathname);
  if (!section || !page) throw new Error(`Page absente de sections.ts : ${pathname}`);
  return (
    <Page titre={page.titre} description={page.description}>
      {section.pages.length > 1 && <Onglets section={section} adresse={pathname} />}
      {children}
    </Page>
  );
}

function Onglets({ section, adresse }: { section: Section; adresse: string }) {
  return (
    <nav aria-label={textes.navigation.rubriques(section.libelle)} className="onglets">
      <ul>
        {section.pages.map(({ chemin, titre }) => (
          <li key={chemin}>
            <Link to={chemin} aria-current={chemin === adresse ? 'page' : undefined}>
              {titre}
            </Link>
          </li>
        ))}
      </ul>
    </nav>
  );
}
