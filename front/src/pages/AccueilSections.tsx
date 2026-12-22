import { Link } from 'react-router-dom';
import { Icone } from '../composants/Icone';
import { useSectionVisee } from '../composants/useSectionVisee';
import { textes } from '../textes';
import { Apercu } from './Apercus';

const { etapes, confiance, artisans } = textes.accueil;

export function Etapes() {
  return (
    <section aria-labelledby="comment-ca-marche">
      <h2 id="comment-ca-marche" ref={useSectionVisee('comment-ca-marche')} tabIndex={-1}>
        {etapes.titre}
      </h2>
      <ol className="trois-colonnes etapes">
        {etapes.liste.map(([titre, texte], rang) => (
          <li key={titre}>
            <Apercu rang={rang} />
            <h3>
              {rang + 1}. {titre}
            </h3>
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
