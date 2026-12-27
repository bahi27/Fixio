type Taille = 'petit' | 'moyen' | 'grand';

interface Proprietes {
  nom: string;
  /** Adresse de la photo de profil, quand la personne en a mis une et qu'on a le droit de la voir. */
  photo?: string | null;
  taille?: Taille;
}

/**
 * Photo de profil, sinon les initiales sur un fond coloré. Décoratif : le nom est toujours écrit à
 * côté. Les visages dessinés de l'accueil ne servent jamais pour une vraie personne.
 */
export function Avatar({ nom, photo, taille = 'moyen' }: Proprietes) {
  const classe = `avatar avatar-${taille}`;
  if (photo) return <img className={classe} src={photo} alt="" />;
  return (
    <span className={`${classe} avatar-teinte-${teinte(nom)}`} aria-hidden="true">
      {initiales(nom)}
    </span>
  );
}

/** « Plomberie Rhône Express » → « PR » */
const initiales = (nom: string) =>
  nom
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((mot) => mot.charAt(0).toUpperCase())
    .join('');

const NOMBRE_TEINTES = 4;

/** La même personne garde la même couleur d'une page à l'autre. */
function teinte(nom: string): number {
  let somme = 0;
  for (const lettre of nom) somme += lettre.charCodeAt(0);
  return somme % NOMBRE_TEINTES;
}
