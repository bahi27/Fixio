/** Initiales d'un nom dans une pastille ronde. Décoratif : le nom est écrit juste à côté. */
export function Avatar({ nom }: { nom: string }) {
  return (
    <span className="avatar" aria-hidden="true">
      {initiales(nom)}
    </span>
  );
}

/** « Plomberie Rhône Express » → « PR » */
const initiales = (nom: string) =>
  nom
    .split(/\s+/)
    .slice(0, 2)
    .map((mot) => mot.charAt(0).toUpperCase())
    .join('');
