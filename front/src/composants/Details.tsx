import type { ReactNode } from 'react';

/** Suite d'informations « intitulé : valeur ». */
export function Details({ lignes }: { lignes: [string, ReactNode][] }) {
  return (
    <dl className="details">
      {lignes.map(([intitule, valeur]) => (
        <div key={intitule}>
          <dt>{intitule}</dt>
          <dd>{valeur}</dd>
        </div>
      ))}
    </dl>
  );
}
