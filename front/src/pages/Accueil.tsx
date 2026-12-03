import { Link } from 'react-router-dom';
import { ACCUEILS, useSession } from '../auth/session';
import { Page } from '../composants/Page';
import { textes } from '../textes';

const { accueil } = textes;

export function Accueil() {
  return (
    <Page titre={accueil.titre}>
      <p>{accueil.introduction}</p>
      <Entrees />
      <section>
        <h2>{accueil.etapesTitre}</h2>
        <ol className="etapes">
          {accueil.etapes.map(({ titre, texte }) => (
            <li key={titre}>
              <strong>{titre}</strong>
              <p>{texte}</p>
            </li>
          ))}
        </ol>
      </section>
      <Garanties />
    </Page>
  );
}

function Entrees() {
  const { data: utilisateur } = useSession();
  if (utilisateur) {
    return (
      <Link to={ACCUEILS[utilisateur.role]} className="bouton bouton-principal">
        {accueil.monEspace}
      </Link>
    );
  }
  return (
    <div className="actions">
      <Link to="/inscription" className="bouton bouton-principal">
        {accueil.publier}
      </Link>
      <Link to="/inscription?role=artisan" className="bouton bouton-secondaire">
        {accueil.devenirArtisan}
      </Link>
    </div>
  );
}

function Garanties() {
  return (
    <section>
      <h2>{accueil.garantiesTitre}</h2>
      <ul className="etapes">
        {accueil.garanties.map((garantie) => (
          <li key={garantie}>{garantie}</li>
        ))}
      </ul>
    </section>
  );
}
