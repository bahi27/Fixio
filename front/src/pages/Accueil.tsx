import { Link } from 'react-router-dom';
import type { Role } from '../api/schemas';
import { useSession } from '../auth/session';
import { Icone } from '../composants/Icone';
import { iconeCategorie, useMetiers } from '../composants/metiers';
import { Page } from '../composants/Page';
import { Recherche } from '../composants/Recherche';
import { textes } from '../textes';
import { AccueilAdmin } from './AccueilAdmin';
import { DernieresArtisan, DernieresClient } from './DernieresDemandes';

const { accueil } = textes;

const TITRES: Record<Role, string> = {
  CLIENT: accueil.titre,
  ARTISAN: accueil.titreArtisan,
  ADMIN: accueil.titreAdmin,
};

export function Accueil() {
  const role = useSession().data?.role;
  return (
    <Page titre={TITRES[role ?? 'CLIENT']} classe="accueil">
      {role !== 'ARTISAN' && role !== 'ADMIN' && <Recherche grande />}
      {role !== 'ARTISAN' && role !== 'ADMIN' && <Categories />}
      <Suite role={role} />
    </Page>
  );
}

/** Ce qui suit la recherche dépend de la personne : ses demandes, ou nos garanties. */
function Suite({ role }: { role: Role | undefined }) {
  if (role === 'CLIENT') return <DernieresClient />;
  if (role === 'ARTISAN') return <DernieresArtisan />;
  if (role === 'ADMIN') return <AccueilAdmin />;
  return <Garanties />;
}

/** Les catégories ne s'affichent qu'une fois lues : elles ne sont qu'un raccourci. */
function Categories() {
  const categories = useMetiers().data?.categories ?? [];
  if (categories.length === 0) return null;
  return (
    <section aria-labelledby="titre-metiers">
      <h2 id="titre-metiers">{accueil.metiers}</h2>
      <ul className="categories">
        {categories.map(({ id, nom }) => (
          <li key={id}>
            <Categorie nom={nom} />
          </li>
        ))}
      </ul>
    </section>
  );
}

function Categorie({ nom }: { nom: string }) {
  return (
    <Link to={`/recherche?q=${encodeURIComponent(nom)}`} className="categorie">
      <span className="pastille-icone">
        <Icone nom={iconeCategorie(nom)} />
      </span>
      {nom}
    </Link>
  );
}

function Garanties() {
  return (
    <>
      <section aria-labelledby="titre-garanties">
        <h2 id="titre-garanties">{accueil.garantiesTitre}</h2>
        <ul className="garanties">
          {accueil.garanties.map(([icone, texte]) => (
            <li key={texte}>
              <span className="pastille-icone">
                <Icone nom={icone} />
              </span>
              {texte}
            </li>
          ))}
        </ul>
      </section>
      <BandeauArtisan />
    </>
  );
}

function BandeauArtisan() {
  return (
    <section className="bandeau-artisan">
      <h2>{accueil.artisanTitre}</h2>
      <Link to="/inscription?role=artisan" className="bouton bouton-secondaire">
        {accueil.artisanLien}
      </Link>
    </section>
  );
}
