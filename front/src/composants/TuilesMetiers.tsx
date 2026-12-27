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
  ['Plomberie', 'metier-plomberie.svg', 'Fuite, évier bouché'],
  ['Électricité', 'metier-electricite.svg', 'Prise, panne, lampe'],
  ['Serrurerie', 'metier-serrurerie.svg', 'Porte claquée, clé'],
  ['Chauffage', 'metier-chauffage.svg', 'Radiateur, eau froide'],
  ['Peinture', 'metier-peinture.svg', 'Mur, plafond, volets'],
  ['Menuiserie', 'metier-menuiserie.svg', 'Porte, parquet'],
  ['Électroménager', 'metier-electromenager.svg', 'Lave-linge, four'],
] as const;

interface Tuile {
  nom: string;
  dessin: string;
  exemples: string;
  vers: string;
}

function tuiles(categories: Metiers['categories']): Tuile[] {
  const presentes = METIERS_EN_AVANT.flatMap(([nom, dessin, exemples]) => {
    const categorie = categories.find((candidate) => memeNom(candidate.nom, nom));
    const vers = `${FORMULAIRE}?domaine=${categorie?.id}`;
    return categorie ? [{ nom: categorie.nom, dessin, exemples, vers }] : [];
  });
  const autre = categories.find((candidate) => memeNom(candidate.nom, 'Autre'));
  const versAutre = autre ? `${FORMULAIRE}?domaine=${autre.id}` : FORMULAIRE;
  const tuileAutre = { nom: t.autre, dessin: 'metier-autre.svg', exemples: t.autreExemples };
  return [...presentes, { ...tuileAutre, vers: versAutre }];
}

export function TuilesMetiers() {
  const categories = useMetiers().data?.categories ?? [];
  return (
    <section aria-labelledby="titre-besoins">
      <h2 id="titre-besoins">{t.titre}</h2>
      <ul className="tuiles">
        {tuiles(categories).map((tuile) => (
          <li key={tuile.nom}>
            <LienTuile tuile={tuile} />
          </li>
        ))}
      </ul>
    </section>
  );
}

const LienTuile = ({ tuile }: { tuile: Tuile }) => (
  <Link to={tuile.vers} className="tuile">
    <img src={`/illustrations/${tuile.dessin}`} alt="" width={40} height={40} />
    <span>
      <strong>{tuile.nom}</strong>
      <span className="tuile-exemples">{tuile.exemples}</span>
    </span>
  </Link>
);
