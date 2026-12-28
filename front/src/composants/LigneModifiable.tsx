import { forwardRef, useId, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import { textes } from '../textes';
import { FermetureLigne } from './fermetureLigne';

const { monCompte: t } = textes;

interface Proprietes {
  etiquette: string;
  valeur: ReactNode;
  /** Ouverte d'emblée quand il manque quelque chose d'indispensable. */
  ouverteAuDepart?: boolean;
  /** Le formulaire de la ligne ; useFermerLigne la referme une fois enregistrée. */
  children: ReactNode;
}

/** Une information et son bouton « Modifier », qui n'ouvre que le formulaire de cette ligne. */
export function LigneModifiable(proprietes: Proprietes) {
  const { etiquette, valeur, ouverteAuDepart = false, children } = proprietes;
  const { ouverte, bouton, fermer, basculer } = useOuverture(ouverteAuDepart);
  const zone = useId();
  return (
    <li className="ligne-modifiable">
      <span className="ligne-modifiable-etiquette">{etiquette}</span>
      <span className="ligne-modifiable-valeur">{valeur}</span>
      <BoutonModifier ref={bouton} {...{ etiquette, ouverte, zone, basculer }} />
      <div id={zone} className="ligne-modifiable-formulaire" hidden={!ouverte}>
        {ouverte && <FermetureLigne.Provider value={fermer}>{children}</FermetureLigne.Provider>}
      </div>
    </li>
  );
}

/** Le focus revient sur « Modifier » quand le formulaire disparaît. */
function useOuverture(auDepart: boolean) {
  const [ouverte, setOuverte] = useState(auDepart);
  const bouton = useRef<HTMLButtonElement>(null);
  const fermer = () => {
    setOuverte(false);
    bouton.current?.focus();
  };
  return { ouverte, bouton, fermer, basculer: () => (ouverte ? fermer() : setOuverte(true)) };
}

interface Bouton {
  etiquette: string;
  ouverte: boolean;
  zone: string;
  basculer: () => void;
}

const BoutonModifier = forwardRef<HTMLButtonElement, Bouton>(function BoutonModifier(
  { etiquette, ouverte, zone, basculer },
  ref,
) {
  return (
    <button
      ref={ref}
      type="button"
      className="lien-bouton"
      aria-expanded={ouverte}
      aria-controls={zone}
      onClick={basculer}
    >
      {ouverte ? t.fermer : t.modifier}
      <span className="visuellement-cache"> : {etiquette}</span>
    </button>
  );
});
