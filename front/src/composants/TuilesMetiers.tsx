import { Link } from 'react-router-dom';
import { textes } from '../textes';
import { Icone } from './Icone';
import type { NomIcone } from './Icone';
import { iconeCategorie, useMetiers } from './metiers';

const { besoins: t } = textes.accueil;
const FORMULAIRE = '/demandes/nouvelle';

/** Une tuile par domaine du catalogue. « Autre besoin » ouvre le formulaire sans rien choisir. */
export function TuilesMetiers() {
  const metiers = useMetiers();
  const categories = metiers.data?.categories ?? [];
  return (
    <section aria-labelledby="titre-besoins">
      <h2 id="titre-besoins">{t.titre}</h2>
      <p>{t.aide}</p>
      <ul className="tuiles">
        {categories.map(({ id, nom }) => (
          <li key={id}>
            <Tuile nom={nom} icone={iconeCategorie(nom)} vers={`${FORMULAIRE}?domaine=${id}`} />
          </li>
        ))}
        <li>
          <Tuile nom={t.autre} icone="plus" vers={FORMULAIRE} />
        </li>
      </ul>
    </section>
  );
}

const Tuile = ({ nom, icone, vers }: { nom: string; icone: NomIcone; vers: string }) => (
  <Link to={vers} className="tuile">
    <span className="pastille-icone">
      <Icone nom={icone} />
    </span>
    {nom}
  </Link>
);
