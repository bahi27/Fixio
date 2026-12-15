import type { ReactNode } from 'react';
import { textes } from '../textes';
import { Etoile } from './Etiquette';

interface Proprietes {
  numero: number;
  titre: string;
  /** L'étape entière est un choix obligatoire, sans étiquette de champ pour porter l'étoile. */
  obligatoire?: boolean;
  children: ReactNode;
}

/** Étape numérotée d'un formulaire long. Le numéro est lu avec le titre : « Étape 2 : … ». */
export function Etape({ numero, titre, obligatoire = false, children }: Proprietes) {
  return (
    <fieldset className="etape">
      <legend>
        <span className="numero-etape" aria-hidden="true">
          {numero}
        </span>
        <span className="visuellement-cache">{textes.commun.etape(numero)}</span>
        <span>
          {titre} {obligatoire && <Etoile />}
        </span>
      </legend>
      {children}
    </fieldset>
  );
}
