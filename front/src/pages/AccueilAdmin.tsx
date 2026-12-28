import { Link } from 'react-router-dom';
import { Icone } from '../composants/Icone';
import { SECTIONS } from '../composants/sections';
import type { Section } from '../composants/sections';

/** Les cinq écrans de l'administration, avec ce qu'on y fait. */
export function AccueilAdmin() {
  return (
    <ul className="grille grille-sections">
      {SECTIONS.ADMIN.map((section) => (
        <li key={section.libelle}>
          <Carte section={section} />
        </li>
      ))}
    </ul>
  );
}

function Carte({ section: { libelle, description, icone, pages } }: { section: Section }) {
  return (
    <Link to={pages[0].chemin} className="carte-section">
      <span className="pastille-icone">
        <Icone nom={icone} />
      </span>
      <span className="carte-section-texte">
        <strong>{libelle}</strong>
        <small>{description}</small>
      </span>
      <Icone nom="fleche" />
    </Link>
  );
}
