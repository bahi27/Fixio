import { useEffect, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { textes } from '../textes';
import { useGrandEcran } from './useGrandEcran';

export interface SectionDetail {
  /** Aussi dans l'adresse (`#messages`) : une section a son lien. */
  id: string;
  titre: string;
  contenu: ReactNode;
}

interface Proprietes {
  sections: SectionDetail[];
}

/**
 * Grand écran : un menu à gauche et une seule section affichée. Petit écran : des sections
 * repliables, la première ouverte. Le contenu reste en place : un texte commencé n'est pas perdu.
 */
export function SectionsDetail({ sections }: Proprietes) {
  const grandEcran = useGrandEcran();
  const visee = useSectionVisee(sections);
  const { ouverte, basculer } = useBascules(visee);
  return (
    <div className="detail-sections">
      {grandEcran && <MenuSections sections={sections} visee={visee} />}
      {sections.map((section) => (
        <Section
          key={section.id}
          section={section}
          ouverte={grandEcran ? section.id === visee : ouverte(section.id)}
          basculer={grandEcran ? undefined : () => basculer(section.id)}
        />
      ))}
    </div>
  );
}

/** Sections dépliées à la main. Un nouveau lien vers une section repliée la déplie. */
function useBascules(visee: string | undefined) {
  const { key } = useLocation();
  const [bascules, setBascules] = useState<Record<string, { key: string; ouverte: boolean }>>({});
  const ouverte = (id: string) => {
    const bascule = bascules[id];
    return id === visee && bascule?.key !== key ? true : (bascule?.ouverte ?? false);
  };
  const basculer = (id: string) =>
    setBascules({ ...bascules, [id]: { key, ouverte: !ouverte(id) } });
  return { ouverte, basculer };
}

/** Section de l'adresse, sinon la première. Y aller par un lien y déplace la lecture. */
function useSectionVisee(sections: SectionDetail[]): string | undefined {
  const { hash, key } = useLocation();
  const visee = sections.find(({ id }) => `#${id}` === hash)?.id;
  const derniere = useRef(key);
  useEffect(() => {
    if (derniere.current === key) return;
    derniere.current = key;
    if (visee) document.getElementById(`titre-${visee}`)?.focus();
  }, [key, visee]);
  return visee ?? sections[0]?.id;
}

function MenuSections({ sections, visee }: Proprietes & { visee: string | undefined }) {
  const { search } = useLocation();
  return (
    <nav aria-label={textes.detail.sections} className="menu-sections">
      <ul>
        {sections.map(({ id, titre }) => (
          <li key={id}>
            <Link
              to={{ search, hash: id }}
              replace
              aria-current={id === visee ? 'true' : undefined}
            >
              {titre}
            </Link>
          </li>
        ))}
      </ul>
    </nav>
  );
}

interface Bloc {
  section: SectionDetail;
  ouverte: boolean;
  /** Absent sur un grand écran : le menu choisit la section. */
  basculer?: () => void;
}

function Section({ section: { id, titre, contenu }, ouverte, basculer }: Bloc) {
  const repliee = !basculer && !ouverte;
  return (
    <section className="detail-section" aria-labelledby={`titre-${id}`} hidden={repliee}>
      <h2 id={`titre-${id}`} tabIndex={-1}>
        {basculer ? <Repli {...{ id, titre, ouverte, basculer }} /> : titre}
      </h2>
      <div id={id} className="detail-contenu" hidden={!ouverte}>
        {contenu}
      </div>
    </section>
  );
}

interface Bouton {
  id: string;
  titre: string;
  ouverte: boolean;
  basculer: () => void;
}

const Repli = ({ id, titre, ouverte, basculer }: Bouton) => (
  <button type="button" aria-expanded={ouverte} aria-controls={id} onClick={basculer}>
    {titre}
  </button>
);
