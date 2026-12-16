import { Link } from 'react-router-dom';
import { Icone } from '../composants/Icone';
import { iconeCategorie } from '../composants/metiers';
import { useSectionVisee } from '../composants/useSectionVisee';
import { textes } from '../textes';

const { etapes, confiance, exemples, artisans } = textes.accueil;

export function Etapes() {
  return (
    <section aria-labelledby="comment-ca-marche">
      <h2 id="comment-ca-marche" ref={useSectionVisee('comment-ca-marche')} tabIndex={-1}>
        {etapes.titre}
      </h2>
      <ol className="trois-colonnes">
        {etapes.liste.map(([titre, texte], rang) => (
          <li key={titre}>
            <span className="numero-etape" aria-hidden="true">
              {rang + 1}
            </span>
            <h3>{titre}</h3>
            <p>{texte}</p>
          </li>
        ))}
      </ol>
    </section>
  );
}

type TextePromesse = (typeof confiance.liste)[number];

const Promesse = ({ promesse: [icone, titre, texte] }: { promesse: TextePromesse }) => (
  <li>
    <span className="pastille-icone">
      <Icone nom={icone} />
    </span>
    <h3>{titre}</h3>
    <p>{texte}</p>
  </li>
);

export function Confiance() {
  return (
    <section aria-labelledby="titre-confiance">
      <h2 id="titre-confiance">{confiance.titre}</h2>
      <ul className="trois-colonnes">
        {confiance.liste.map((promesse) => (
          <Promesse key={promesse[1]} promesse={promesse} />
        ))}
      </ul>
      <Link to="/securite" className="lien-suite">
        {confiance.lien}
      </Link>
    </section>
  );
}

export function Exemples() {
  return (
    <section aria-labelledby="titre-exemples">
      <h2 id="titre-exemples">{exemples.titre}</h2>
      <p>{exemples.aide}</p>
      <ul className="trois-colonnes">
        {exemples.liste.map(({ metier, titre, budget, offres }) => (
          <li key={titre} className="carte-exemple">
            <span className="pastille-texte avec-icone">
              <Icone nom={iconeCategorie(metier)} />
              {metier}
            </span>
            <h3>{titre}</h3>
            <p>{exemples.resume(budget, offres)}</p>
          </li>
        ))}
      </ul>
    </section>
  );
}

export function BandeauArtisan() {
  return (
    <section className="bandeau-artisan" aria-labelledby="artisans">
      <div>
        <h2 id="artisans" ref={useSectionVisee('artisans')} tabIndex={-1}>
          {artisans.titre}
        </h2>
        <p>{artisans.texte}</p>
      </div>
      <Link to="/inscription?role=artisan" className="bouton bouton-principal">
        {artisans.bouton}
      </Link>
    </section>
  );
}
