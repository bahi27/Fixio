import { useQuery } from '@tanstack/react-query';
import { annulerMissionClient, lireMissionClient } from '../api/missions';
import type { Mission, MissionClient as Detail } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { AvisMission } from '../composants/AvisMission';
import { BlocPaiement } from '../composants/BlocPaiement';
import { Conversation } from '../composants/Conversation';
import { Donnees } from '../composants/Donnees';
import { FicheMission } from '../composants/FicheMission';
import { Page } from '../composants/Page';
import { useIdentifiant } from '../composants/parametres';
import { textes } from '../textes';

const { missions: t } = textes;

export function MissionClient() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['mission', id], queryFn: () => lireMissionClient(id) });
  return (
    <Page titre={requete.data?.titreDemande ?? t.detail}>
      <Donnees requete={requete}>{(detail) => <Contenu detail={detail} />}</Donnees>
    </Page>
  );
}

function Contenu({ detail }: { detail: Detail }) {
  return (
    <>
      <FicheMission
        mission={detail.mission}
        adresse={detail.adresse}
        role={t.artisan}
        nom={detail.artisanNomAffichage}
        telephone={detail.artisanTelephone}
      >
        <BlocPaiement cote="clients" mission={detail.mission} />
        <Annulation mission={detail.mission} />
        {detail.mission.statut === 'TERMINEE' && <AvisMission missionId={detail.mission.id} />}
        <Conversation cote="clients" mission={detail.mission} autre={t.artisan} />
      </FicheMission>
    </>
  );
}

function Annulation({ mission: { id, statut } }: { mission: Mission }) {
  if (statut !== 'PLANIFIEE') return null;
  return (
    <section>
      <ActionConfirmee
        libelle={t.annulerAction}
        titre={t.annulerTitre}
        texte={t.annulerConfirmation}
        apparence="danger"
        action={() => annulerMissionClient(id)}
        reussite={t.annulee}
      />
    </section>
  );
}
