import { textes } from '../textes';

/** Étoile rouge d'un champ obligatoire. Les lecteurs d'écran lisent `required`, pas l'étoile. */
export function Etoile() {
  return (
    <span className="etoile" aria-hidden="true">
      *
    </span>
  );
}

/** Explication de l'étoile, en haut de chaque formulaire qui a un champ obligatoire. */
export function MentionObligatoire() {
  return (
    <p className="mention-obligatoire">
      <Etoile /> {textes.commun.champObligatoire}
    </p>
  );
}

interface Proprietes {
  /** Identifiant du champ décrit. */
  pour: string;
  texte: string;
  facultatif?: boolean;
}

/** L'étoile est à côté de l'étiquette, pas dedans : le nom lu du champ reste court. */
export function Etiquette({ pour, texte, facultatif = false }: Proprietes) {
  return (
    <div className="etiquette">
      <label htmlFor={pour}>
        {texte}
        {facultatif && <span className="discret"> {textes.commun.facultatif}</span>}
      </label>
      {!facultatif && <Etoile />}
    </div>
  );
}
