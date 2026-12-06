import type { ReactNode } from 'react';
import { textes } from '../textes';

interface Proprietes {
  numero: number;
  titre: string;
  children: ReactNode;
}

/** Étape numérotée d'un formulaire long. Le numéro est lu avec le titre : « Étape 2 : … ». */
export function Etape({ numero, titre, children }: Proprietes) {
  return (
    <fieldset className="etape">
      <legend>
        <span className="numero-etape" aria-hidden="true">
          {numero}
        </span>
        <span className="visuellement-cache">{textes.commun.etape(numero)}</span>
        {titre}
      </legend>
      {children}
    </fieldset>
  );
}
