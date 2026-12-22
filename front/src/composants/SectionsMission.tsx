import type { UseQueryResult } from '@tanstack/react-query';
import type { Cote } from '../api/echanges';
import type { Mission, PaiementDeLaMission } from '../api/schemas';
import { textes } from '../textes';
import { BlocPaiement } from './BlocPaiement';
import { Conversation } from './Conversation';
import { Donnees } from './Donnees';
import { SectionDetail } from './SectionDetail';

const { detail: t } = textes;

interface Proprietes {
  cote: Cote;
  mission: Mission;
  /** L'autre participant : « Artisan » ou « Client ». */
  autre: string;
  paiement: UseQueryResult<PaiementDeLaMission>;
}

/** Paiement puis messages : les mêmes sections pour les deux participants. */
export function SectionsMission({ cote, mission, autre, paiement }: Proprietes) {
  const { data: suivi } = paiement;
  const sansObjet = suivi && !suivi.enLigne && !suivi.paiement;
  return (
    <>
      {!sansObjet && (
        <SectionDetail id="paiement" titre={t.paiement}>
          <Donnees requete={paiement}>{(lu) => <BlocPaiement cote={cote} suivi={lu} />}</Donnees>
        </SectionDetail>
      )}
      <SectionDetail id="messages" titre={t.messages}>
        <Conversation cote={cote} mission={mission} autre={autre} />
      </SectionDetail>
    </>
  );
}
