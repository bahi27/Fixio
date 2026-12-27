import { useQuery } from '@tanstack/react-query';
import { lireAvisDeLaMission } from '../api/echanges';
import { annulerMissionClient, lireMissionClient } from '../api/missions';
import type { Mission, MissionClient as Detail } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { AvisMission } from '../composants/AvisMission';
import { Confirmation, Payer } from '../composants/BlocPaiement';
import { BoiteEtape } from '../composants/BoiteEtape';
import { Chargement, Donnees } from '../composants/Donnees';
import { historiqueMission } from '../composants/historiqueMission';
import { PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { etapeMissionClient } from '../composants/prochaineEtape';
import { ResumeMission, sousTitreMission } from '../composants/ResumeMission';
import { HistoriqueSimple, SectionDetail } from '../composants/SectionDetail';
import { pageDecrite } from '../composants/sections';
import { SectionsMission } from '../composants/SectionsMission';
import { useSuiviPaiement } from '../composants/useSuiviPaiement';
import { textes } from '../textes';

const { missions: t, detail: titres } = textes;

export function MissionClient() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['mission', id], queryFn: () => lireMissionClient(id) });
  const { data } = requete;
  return (
    <PageDetail
      retour={pageDecrite('/missions')}
      titre={data?.titreDemande ?? t.detail}
      sousTitre={data ? sousTitreMission(data.mission) : []}
      statut={data?.mission.statut}
    >
      <Donnees requete={requete}>{(detail) => <Contenu detail={detail} />}</Donnees>
    </PageDetail>
  );
}

/** Le paiement et l'avis décident de la prochaine étape : elle ne s'affiche qu'une fois connue. */
function Contenu({ detail }: { detail: Detail }) {
  const { mission } = detail;
  const { requete: paiement, retour } = useSuiviPaiement('clients', mission.id);
  const avis = useAvis(mission);
  if (paiement.isPending || avis.isLoading) return <Chargement />;
  const { data: suivi } = paiement;
  return (
    <>
      <Etape situation={{ mission, suivi, retour, avisDonne: Boolean(avis.data?.avis) }} />
      <Resume detail={detail} />
      <SectionsMission {...{ mission, paiement }} {...COTE} moyens={detail.moyensPaiement} />
      {mission.statut === 'TERMINEE' && <SectionAvis missionId={mission.id} requete={avis} />}
      <HistoriqueSimple evenements={historiqueMission(mission, suivi?.paiement, 'clients')} />
    </>
  );
}

const COTE = { cote: 'clients', autre: t.artisan } as const;

function Resume({ detail }: { detail: Detail }) {
  const { mission, adresse, artisanNomAffichage: nom, artisanTelephone: telephone } = detail;
  return (
    <ResumeMission
      contact={{ mission, adresse, role: t.artisan, nom, telephone }}
      actions={mission.statut === 'PLANIFIEE' && <Annulation id={mission.id} />}
    />
  );
}

/** Le client donne son avis une fois la mission terminée. */
const useAvis = ({ id, statut }: Mission) =>
  useQuery({
    queryKey: ['avis-mission', id],
    queryFn: () => lireAvisDeLaMission(id),
    enabled: statut === 'TERMINEE',
  });

const SectionAvis = (proprietes: Parameters<typeof AvisMission>[0]) => (
  <SectionDetail id="avis" titre={titres.avis}>
    <AvisMission {...proprietes} />
  </SectionDetail>
);

function Etape({ situation }: { situation: Parameters<typeof etapeMissionClient>[0] }) {
  const { mission } = situation;
  return (
    <BoiteEtape etape={etapeMissionClient(situation)}>
      {(action) =>
        action === 'PAYER' ? <Payer mission={mission} /> : <Confirmation missionId={mission.id} />
      }
    </BoiteEtape>
  );
}

const Annulation = ({ id }: { id: number }) => (
  <ActionConfirmee
    libelle={t.annulerAction}
    titre={t.annulerTitre}
    texte={t.annulerConfirmation}
    apparence="danger"
    action={() => annulerMissionClient(id)}
    reussite={t.annulee}
  />
);
