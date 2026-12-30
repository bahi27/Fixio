import { useState } from 'react';
import { Bouton } from '../composants/Bouton';
import { textes } from '../textes';
import { FormulaireConnexion } from './Connexion';
import { FormulaireInscription } from './Inscription';

const { nouvelleDemande: t } = textes;

/** Fin du formulaire d'un visiteur : dès que sa session est ouverte, la page montre sa demande. */
export function CompteDemande() {
  const [dejaInscrit, setDejaInscrit] = useState(false);
  return (
    <>
      <h2 tabIndex={-1} ref={prendreLeFocus}>
        {t.compteTitre}
      </h2>
      <p className="information">{t.compteAide}</p>
      <Bouton apparence="secondaire" onClick={() => setDejaInscrit(!dejaInscrit)}>
        {dejaInscrit ? t.creerUnCompte : t.jaiUnCompte}
      </Bouton>
      {dejaInscrit ? <FormulaireConnexion /> : <FormulaireInscription clientSeulement />}
    </>
  );
}

/** Le bouton « Continuer » a disparu : la lecture reprend au titre. */
const prendreLeFocus = (titre: HTMLElement | null) => titre?.focus();
