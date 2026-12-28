import type { UseQueryResult } from '@tanstack/react-query';
import type { Cote } from '../api/echanges';
import type { Mission, PaiementDeLaMission } from '../api/schemas';
import { textes } from '../textes';
import { BlocPaiement } from './BlocPaiement';
import { Donnees } from './Donnees';
import { DeclarationPaiement } from './PaiementDirect';
import { SectionDetail } from './SectionDetail';

const { detail: t } = textes;

interface Proprietes {
  cote: Cote;
  mission: Mission;
  paiement: UseQueryResult<PaiementDeLaMission>;
}

/**
 * Paiement en ligne : son suivi. Paiement direct : « J'ai payé » une fois la mission finie ; avant,
 * les moyens acceptés sont déjà dans le résumé du rendez-vous.
 */
export function PaiementMission({ cote, mission, paiement }: Proprietes) {
  const { data: suivi } = paiement;
  const enLigne = !suivi || suivi.enLigne || suivi.paiement;
  if (!enLigne && mission.statut !== 'TERMINEE') return null;
  return (
    <SectionDetail id="paiement" titre={t.paiement}>
      {enLigne ? (
        <Donnees requete={paiement}>{(lu) => <BlocPaiement cote={cote} suivi={lu} />}</Donnees>
      ) : (
        <DeclarationPaiement cote={cote} mission={mission} />
      )}
    </SectionDetail>
  );
}
