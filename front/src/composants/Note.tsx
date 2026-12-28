import { textes } from '../textes';
import { Icone } from './Icone';

const { avis: t } = textes;

/** Note décimale à la française : 4,5. */
export const formaterNote = (note: number) =>
  note.toLocaleString('fr-FR', { minimumFractionDigits: 1, maximumFractionDigits: 1 });

/** Moyenne et nombre d'avis d'un artisan ; rien d'inventé tant qu'il n'a aucun avis. */
export function Note({ moyenne, nombre }: { moyenne: number; nombre: number }) {
  if (nombre === 0) return <span className="note discret">{t.aucun}</span>;
  return (
    <span className="note" role="img" aria-label={t.note(formaterNote(moyenne), nombre)}>
      <Icone nom="etoile" />
      <strong aria-hidden="true">{formaterNote(moyenne)}</strong>
      <span aria-hidden="true">({nombre})</span>
    </span>
  );
}

/** Note entière d'un avis, en étoiles pleines et vides. */
export function Etoiles({ note }: { note: number }) {
  return (
    <span className="etoiles" role="img" aria-label={t.etoiles(note)}>
      {[1, 2, 3, 4, 5].map((rang) => (
        <span key={rang} className={rang <= note ? 'pleine' : 'vide'} aria-hidden="true">
          ★
        </span>
      ))}
    </span>
  );
}
