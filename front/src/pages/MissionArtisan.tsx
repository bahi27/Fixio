import { useQuery } from '@tanstack/react-query';
import { lireMissionArtisan } from '../api/missions';
import type { Mission, MissionArtisan as Detail } from '../api/schemas';
import {
  ActionMissionArtisan,
  AnnulationArtisan,
  Planification,
} from '../composants/ActionsMissionArtisan';
import { Chargement, Donnees } from '../composants/Donnees';
import { LienSection } from '../composants/LienSection';
import { CorpsDetail, PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { reperesMission } from '../composants/ResumeMission';
import { pageDecrite } from '../composants/sections';
import { sectionsMission } from '../composants/sectionsMission';
import { missionOuverte, suiteArtisan } from '../composants/suiteMission';
import type { ActionArtisan } from '../composants/suiteMission';
import { useSuiviPaiement } from '../composants/useSuiviPaiement';
import { textes } from '../textes';

const { missions: t } = textes;

export function MissionArtisan() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['mission', id], queryFn: () => lireMissionArtisan(id) });
  const titre = requete.data ? t.titreDetail(requete.data.titreDemande) : t.detail;
  return (
    <PageDetail
      titre={titre}
      parents={[pageDecrite('/artisan/missions')]}
      statut={requete.data?.mission.statut}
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
  const [etape, action] = suiteArtisan({ mission, suivi: paiement.data });
  const contact = { mission, adresse, role: t.client, nom, telephone };
  return (
    <CorpsDetail
      reperes={reperesMission(contact)}
      etape={etape}
      action={<ActionMissionArtisan action={action} mission={mission} />}
      autresActions={autresActions(mission, action)}
      sections={sectionsMission({ cote: 'artisans', contact, paiement })}
      zoneSensible={missionOuverte(mission) && <AnnulationArtisan id={mission.id} />}
    />
  );
}

/** Null quand il ne reste rien à proposer : le menu disparaît. */
function autresActions(mission: Mission, principale: ActionArtisan) {
  const deplacer = mission.statut === 'PLANIFIEE' && mission.datePlanifiee;
  const ecrire = missionOuverte(mission) && principale !== 'ECRIRE';
  if (!deplacer && !ecrire) return null;
  return (
    <>
      {deplacer && <Planification id={mission.id} libelle={t.deplacer} apparence="secondaire" />}
      {ecrire && <LienSection section="messages" texte={t.ecrireClient} apparence="secondaire" />}
    </>
  );
}
