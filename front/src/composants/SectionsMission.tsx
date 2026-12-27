import type { UseQueryResult } from '@tanstack/react-query';
import type { Cote } from '../api/echanges';
import type { Mission, MoyenPaiement, PaiementDeLaMission } from '../api/schemas';
import { textes } from '../textes';
import { BlocPaiement } from './BlocPaiement';
import { Conversation } from './Conversation';
import { Donnees } from './Donnees';
import { DeclarationPaiement, MoyensPaiement } from './PaiementDirect';
import { SectionDetail } from './SectionDetail';

const { detail: t } = textes;

interface Proprietes {
  cote: Cote;
  mission: Mission;
  /** L'autre participant : « Artisan » ou « Client ». */
  autre: string;
  paiement: UseQueryResult<PaiementDeLaMission>;
  /** Moyens acceptés par l'artisan : le client seul les lit. */
  moyens?: MoyenPaiement[];
}

/** Paiement puis messages : les mêmes sections pour les deux participants. */
export function SectionsMission({ cote, mission, autre, paiement, moyens }: Proprietes) {
  const { data: suivi } = paiement;
  const enLigne = !suivi || suivi.enLigne || suivi.paiement;
  return (
    <>
      {enLigne ? (
        <SectionDetail id="paiement" titre={t.paiement}>
          <Donnees requete={paiement}>{(lu) => <BlocPaiement cote={cote} suivi={lu} />}</Donnees>
        </SectionDetail>
      ) : (
        <PaiementDirect cote={cote} mission={mission} moyens={moyens} />
      )}
      <SectionDetail id="messages" titre={t.messages}>
        <Conversation cote={cote} mission={mission} autre={autre} />
      </SectionDetail>
    </>
  );
}

/** Le client paie l'artisan lui-même : comment, puis « J'ai payé » une fois la mission finie. */
function PaiementDirect({ cote, mission, moyens }: Omit<Proprietes, 'autre' | 'paiement'>) {
  const terminee = mission.statut === 'TERMINEE';
  if (!moyens && !terminee) return null;
  return (
    <SectionDetail id="paiement" titre={t.paiement}>
      {moyens && <MoyensPaiement moyens={moyens} />}
      {terminee && <DeclarationPaiement cote={cote} mission={mission} />}
    </SectionDetail>
  );
}
