import { formaterDateHeure } from '../format';

export interface Evenement {
  date: string;
  quoi: string;
  qui?: string;
}

/** Changements d'état, du plus ancien au plus récent : date, quoi, qui. */
export function Chronologie({ evenements }: { evenements: Evenement[] }) {
  const ordonnes = [...evenements].sort((a, b) => Date.parse(a.date) - Date.parse(b.date));
  return (
    <ol className="chronologie">
      {ordonnes.map(({ date, quoi, qui }) => (
        <li key={`${date} ${quoi}`}>
          <time dateTime={date}>{formaterDateHeure(date)}</time>
          <strong>{quoi}</strong>
          {qui && <span>{qui}</span>}
        </li>
      ))}
    </ol>
  );
}
