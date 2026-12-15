import { Link, useSearchParams } from 'react-router-dom';
import type { Metiers } from '../api/metiers';
import type { Specialite } from '../api/schemas';
import { Donnees } from '../composants/Donnees';
import { Icone } from '../composants/Icone';
import { EtatVide } from '../composants/Liste';
import { chercherMetiers, iconeCategorie, nomCategorie, useMetiers } from '../composants/metiers';
import { Page } from '../composants/Page';
import { LienVers } from '../composants/SuiteListeVide';
import { textes } from '../textes';

const { recherche: t } = textes;

/** Métiers qui répondent à la recherche. Chacun ouvre le formulaire de demande. */
export function Recherche() {
  const texte = (useSearchParams()[0].get('q') ?? '').trim();
  const metiers = useMetiers();
  return (
    <Page titre={texte ? t.resultats(texte) : t.titre}>
      <Donnees requete={metiers}>{(liste) => <Resultats metiers={liste} texte={texte} />}</Donnees>
    </Page>
  );
}

function Resultats({ metiers, texte }: { metiers: Metiers; texte: string }) {
  const trouves = chercherMetiers(metiers, texte);
  if (trouves.length === 0) {
    return (
      <EtatVide texte={t.aucun}>
        <LienVers chemin="/recherche" texte={t.tous} />
      </EtatVide>
    );
  }
  return (
    <ul className="grille grille-metiers">
      {trouves.map((specialite) => (
        <li key={specialite.id}>
          <CarteMetier specialite={specialite} categorie={nomCategorie(metiers, specialite)} />
        </li>
      ))}
    </ul>
  );
}

export function CarteMetier({
  specialite,
  categorie,
}: {
  specialite: Specialite;
  categorie: string;
}) {
  return (
    <Link to={`/demandes/nouvelle?metier=${specialite.id}`} className="carte-metier">
      <span className="pastille-icone">
        <Icone nom={iconeCategorie(categorie)} />
      </span>
      <span className="carte-metier-texte">
        <strong>{specialite.nom}</strong>
        <small>{categorie}</small>
      </span>
      <Icone nom="fleche" />
    </Link>
  );
}
