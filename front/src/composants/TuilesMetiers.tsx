import { Link } from 'react-router-dom';
import type { Metiers } from '../api/metiers';
import { textes } from '../textes';
import { memeNom, useMetiers } from './metiers';

const { besoins: t } = textes.accueil;
const FORMULAIRE = '/demandes/nouvelle';

/**
 * Domaines mis en avant sur l'accueil, dans cet ordre, avec leur dessin. Un domaine absent du catalogue
 * n'est pas affiché ; « Autre besoin » ouvre le formulaire, qui propose tout le catalogue.
 */
export const METIERS_EN_AVANT = [
  ['Plomberie', 'metier-plomberie.svg'],
  ['Électricité', 'metier-electricite.svg'],
  ['Serrurerie', 'metier-serrurerie.svg'],
  ['Chauffage', 'metier-chauffage.svg'],
  ['Peinture', 'metier-peinture.svg'],
  ['Menuiserie', 'metier-menuiserie.svg'],
  ['Électroménager', 'metier-electromenager.svg'],
] as const;

interface Tuile {
  nom: string;
  dessin: string;
  vers: string;
}

function tuiles(categories: Metiers['categories']): Tuile[] {
  const presentes = METIERS_EN_AVANT.flatMap(([nom, dessin]) => {
    const categorie = categories.find((candidate) => memeNom(candidate.nom, nom));
    return categorie
      ? [{ nom: categorie.nom, dessin, vers: `${FORMULAIRE}?domaine=${categorie.id}` }]
      : [];
  });
  const autre = categories.find((candidate) => memeNom(candidate.nom, 'Autre'));
  const versAutre = autre ? `${FORMULAIRE}?domaine=${autre.id}` : FORMULAIRE;
  return [...presentes, { nom: t.autre, dessin: 'metier-autre.svg', vers: versAutre }];
}

export function TuilesMetiers() {
  const categories = useMetiers().data?.categories ?? [];
  return (
    <section aria-labelledby="titre-besoins">
      <h2 id="titre-besoins">{t.titre}</h2>
      <ul className="tuiles">
        {tuiles(categories).map((tuile) => (
          <li key={tuile.nom}>
            <Link to={tuile.vers} className="tuile">
              <img src={`/illustrations/${tuile.dessin}`} alt="" width={64} height={64} />
              {tuile.nom}
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}
