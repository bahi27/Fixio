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
import { Conversation } from '../composants/Conversation';
import { PaiementMission } from '../composants/PaiementMission';
import { ProgressionMission } from '../composants/ProgressionMission';
import { ResumeMission } from '../composants/ResumeMission';
import { HistoriqueSimple } from '../composants/SectionDetail';
import { pageDecrite } from '../composants/sections';
import { etapesFaites, titreMission } from '../composants/titreMission';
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
      titre={
        data ? titreMission(data.mission, { cote: 'artisans', autre: data.clientPrenom }) : t.detail
      }
      sousTitre={data ? [t.pour(data.titreDemande)] : []}
    >
      <Donnees requete={requete}>{(detail) => <Contenu detail={detail} />}</Donnees>
    </PageDetail>
  );
}

/** Le paiement décide de la prochaine étape : elle ne s'affiche qu'une fois connue. */
function Contenu({ detail }: { detail: Detail }) {
  const { mission } = detail;
  const { requete: paiement } = useSuiviPaiement('artisans', mission.id);
  if (paiement.isPending) return <Chargement />;
  const { data: suivi } = paiement;
  return (
    <>
      <ProgressionMission etapes={t.etapesArtisan} faites={etapesFaites(mission, false)} />
      <BoiteEtape etape={etapeMissionArtisan({ mission, suivi })}>
        {(action) => <ActionMissionArtisan action={action} id={mission.id} />}
      </BoiteEtape>
      <Rencontre detail={detail} />
      <PaiementMission cote="artisans" mission={mission} paiement={paiement} />
      <HistoriqueSimple evenements={historiqueMission(mission, suivi?.paiement, 'artisans')} />
    </>
  );
}

/** Le rendez-vous à côté des messages ; sur téléphone, le rendez-vous d'abord. */
function Rencontre({ detail }: { detail: Detail }) {
  const { mission, adresse, clientTelephone: telephone } = detail;
  const nom = detail.clientPrenom ?? t.client;
  return (
    <div className="mission-grille">
      <ResumeMission
        contact={{ mission, adresse, nom, telephone }}
        actions={missionOuverte(mission) && <ActionsSecondaires mission={mission} />}
      />
      <Conversation cote="artisans" mission={mission} autre={nom} photo={detail.clientPhoto} />
    </div>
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
