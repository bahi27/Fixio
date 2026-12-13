import type { ReactNode } from 'react';
import { textes } from '../textes';
import { Bouton } from './Bouton';
import { ContexteErreurs } from './useFormulaire';
import type { EtatFormulaire } from './useFormulaire';
import { ResumeErreurs } from './ResumeErreurs';

interface Proprietes {
  etat: EtatFormulaire;
  envoi: string;
  children: ReactNode;
}

/** La validation du navigateur est coupée : nos messages sont en français et restent affichés. */
export function Formulaire({ etat, envoi, children }: Proprietes) {
  return (
    <form noValidate className="formulaire" onSubmit={etat.soumettre}>
      <ResumeErreurs erreurs={etat.erreurs} generale={etat.generale} />
      <ContexteErreurs.Provider value={etat.erreurs}>{children}</ContexteErreurs.Provider>
      <Bouton type="submit" enCours={etat.enCours}>
        {etat.enCours ? textes.commun.enCours : envoi}
      </Bouton>
    </form>
  );
}
