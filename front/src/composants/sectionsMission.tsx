import type { UseQueryResult } from '@tanstack/react-query';
import type { Cote } from '../api/echanges';
import type { PaiementDeLaMission } from '../api/schemas';
import { textes } from '../textes';
import { BlocPaiement } from './BlocPaiement';
import { Conversation } from './Conversation';
import { Donnees } from './Donnees';
import { historiqueMission } from './historiqueMission';
import { ResumeMission } from './ResumeMission';
import type { Contact } from './ResumeMission';
import { sectionHistorique, sectionResume } from './sectionsCommunes';
import type { SectionDetail } from './SectionsDetail';

const { detail: t } = textes;

interface Proprietes {
  cote: Cote;
  contact: Contact;
  paiement: UseQueryResult<PaiementDeLaMission>;
  /** Seul le client donne un avis, après la mission. */
  avis?: SectionDetail;
}

/** Mêmes sections pour les deux participants, de la plus utile à la moins utile. */
export function sectionsMission({ cote, contact, paiement, avis }: Proprietes): SectionDetail[] {
  const { mission, role } = contact;
  const { data: suivi } = paiement;
  const messages = <Conversation cote={cote} mission={mission} autre={role} />;
  return [
    sectionResume(<ResumeMission {...contact} />),
    { id: 'messages', titre: t.messages, contenu: messages },
    ...sectionPaiement(cote, paiement),
    ...(avis ? [avis] : []),
    sectionHistorique(historiqueMission(mission, suivi?.paiement, cote)),
  ];
}

/** Rien à montrer quand le paiement en ligne est coupé et que la mission n'a jamais été payée. */
function sectionPaiement(
  cote: Cote,
  requete: UseQueryResult<PaiementDeLaMission>,
): SectionDetail[] {
  if (requete.data && !requete.data.enLigne && !requete.data.paiement) return [];
  const contenu = (
    <Donnees requete={requete}>{(suivi) => <BlocPaiement cote={cote} suivi={suivi} />}</Donnees>
  );
  return [{ id: 'paiement', titre: t.paiement, contenu }];
}
