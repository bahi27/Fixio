import { useQuery } from '@tanstack/react-query';
import { lireMissionArtisan } from '../api/missions';
import type { Mission, MissionArtisan as Detail } from '../api/schemas';
import {
  ActionMissionArtisan,
  AnnulationArtisan,
  Planification,
} from '../composants/ActionsMissionArtisan';
import { BoiteEtape } from '../composants/BoiteEtape';
import { Chargement, Donnees } from '../composants/Donnees';
import { historiqueMission } from '../composants/historiqueMission';
import { PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { etapeMissionArtisan, missionOuverte } from '../composants/prochaineEtape';
import { ResumeMission, sousTitreMission } from '../composants/ResumeMission';
import { HistoriqueSimple } from '../composants/SectionDetail';
import { pageDecrite } from '../composants/sections';
import { SectionsMission } from '../composants/SectionsMission';
import { useSuiviPaiement } from '../composants/useSuiviPaiement';
import { textes } from '../textes';

const { missions: t } = textes;

export function MissionArtisan() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['mission', id], queryFn: () => lireMissionArtisan(id) });
  const { data } = requete;
  return (
    <PageDetail
      retour={pageDecrite('/artisan/missions')}
      titre={data?.titreDemande ?? t.detail}
      sousTitre={data ? sousTitreMission(data.mission) : []}
      statut={data?.mission.statut}
    >
      <Donnees requete={requete}>{(detail) => <Contenu detail={detail} />}</Donnees>
    </PageDetail>
  );
}

/** Le paiement décide de la prochaine étape : elle ne s'affiche qu'une fois connue. */
function Contenu({ detail }: { detail: Detail }) {
  const { mission, adresse, clientPrenom: nom, clientTelephone: telephone } = detail;
  const { requete: paiement } = useSuiviPaiement('artisans', mission.id);
  if (paiement.isPending) return <Chargement />;
  const { data: suivi } = paiement;
  return (
    <>
      <BoiteEtape etape={etapeMissionArtisan({ mission, suivi })}>
        {(action) => <ActionMissionArtisan action={action} id={mission.id} />}
      </BoiteEtape>
      <ResumeMission
        contact={{ mission, adresse, role: t.client, nom, telephone }}
        actions={missionOuverte(mission) && <ActionsSecondaires mission={mission} />}
      />
      <SectionsMission cote="artisans" mission={mission} autre={t.client} paiement={paiement} />
      <HistoriqueSimple evenements={historiqueMission(mission, suivi?.paiement, 'artisans')} />
    </>
  );
}

const ActionsSecondaires = ({ mission: { id, statut, datePlanifiee } }: { mission: Mission }) => (
  <>
    {statut === 'PLANIFIEE' && datePlanifiee && (
      <Planification id={id} libelle={t.deplacer} apparence="secondaire" />
    )}
    <AnnulationArtisan id={id} />
  </>
);
