import type { ReactNode } from 'react';
import { textes } from '../textes';
import { Bouton } from './Bouton';
import type { Apparence } from './Bouton';
import { MentionObligatoire } from './Etiquette';
import { ContexteErreurs } from './useFormulaire';
import type { EtatFormulaire } from './useFormulaire';
import { ResumeErreurs } from './ResumeErreurs';

interface Proprietes {
  etat: EtatFormulaire;
  envoi: string;
  /** Une page n'a qu'un bouton principal : un formulaire annexe prend un bouton secondaire. */
  apparence?: Apparence;
  /** Aucun champ n'est obligatoire : la ligne qui explique l'étoile disparaît. */
  toutFacultatif?: boolean;
  children: ReactNode;
}

/** La validation du navigateur est coupée : nos messages sont en français et restent affichés. */
export function Formulaire(proprietes: Proprietes) {
  const { etat, envoi, apparence, toutFacultatif = false, children } = proprietes;
  return (
    <form noValidate className="formulaire" onSubmit={etat.soumettre}>
      <ResumeErreurs erreurs={etat.erreurs} generale={etat.generale} />
      {!toutFacultatif && <MentionObligatoire />}
      <ContexteErreurs.Provider value={etat.erreurs}>{children}</ContexteErreurs.Provider>
      <Bouton type="submit" apparence={apparence} enCours={etat.enCours}>
        {etat.enCours ? textes.commun.enCours : envoi}
      </Bouton>
    </form>
  );
}
