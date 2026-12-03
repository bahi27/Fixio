import { textes } from '../textes';

/** Dernier recours : une erreur d'affichage ne laisse jamais une page blanche. */
export function PageEnErreur() {
  return (
    <main className="largeur">
      <h1>{textes.commun.marque}</h1>
      <p role="alert">{textes.commun.erreurAffichage}</p>
      <a href="/">{textes.commun.retourAccueil}</a>
    </main>
  );
}
