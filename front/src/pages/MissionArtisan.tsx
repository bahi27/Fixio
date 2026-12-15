import { useQuery } from '@tanstack/react-query';
import { z } from 'zod';
import {
  annulerMissionArtisan,
  demarrerMission,
  lireMissionArtisan,
  planifierMission,
  terminerMission,
} from '../api/missions';
import type { Mission, MissionArtisan as Detail } from '../api/schemas';
import { Action, ActionConfirmee } from '../composants/Action';
import { useAnnoncer } from '../composants/annonce';
import { BlocPaiement } from '../composants/BlocPaiement';
import { Champ } from '../composants/Champ';
import { Conversation } from '../composants/Conversation';
import { Donnees } from '../composants/Donnees';
import { FicheMission } from '../composants/FicheMission';
import { Formulaire } from '../composants/Formulaire';
import { Page } from '../composants/Page';
import { useIdentifiant } from '../composants/parametres';
import { useFormulaire } from '../composants/useFormulaire';
import { dateHeureFuture } from '../regles';
import { textes } from '../textes';

const { missions: t } = textes;
const schemaDate = z.object({ datePlanifiee: dateHeureFuture });

export function MissionArtisan() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['mission', id], queryFn: () => lireMissionArtisan(id) });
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
        role={t.client}
        nom={detail.clientPrenom}
        telephone={detail.clientTelephone}
      >
        <BlocPaiement cote="artisans" mission={detail.mission} />
        <Etapes mission={detail.mission} />
        <Conversation cote="artisans" mission={detail.mission} autre={t.client} />
      </FicheMission>
    </>
  );
}

/** Actions possibles dans l'état actuel. Le serveur refuse les autres. */
function Etapes({ mission }: { mission: Mission }) {
  const { statut, datePlanifiee } = mission;
  if (statut !== 'PLANIFIEE' && statut !== 'EN_COURS') return null;
  return (
    <section>
      <h2>{t.suite}</h2>
      {statut === 'PLANIFIEE' && <Planification mission={mission} />}
      <div className="actions">
        {statut === 'PLANIFIEE' && datePlanifiee && <Demarrage id={mission.id} />}
        {statut === 'EN_COURS' && <Fin id={mission.id} />}
        <Annulation id={mission.id} />
      </div>
    </section>
  );
}

function Planification({ mission: { id, datePlanifiee } }: { mission: Mission }) {
  const annoncer = useAnnoncer();
  const etat = useFormulaire(schemaDate, async (valeurs) => {
    await planifierMission(id, valeurs.datePlanifiee);
    annoncer(t.planifieeOk);
  });
  return (
    <Formulaire
      etat={etat}
      envoi={datePlanifiee ? t.deplacer : t.planifier}
      apparence={datePlanifiee ? 'secondaire' : 'principal'}
    >
      <Champ nom="datePlanifiee" type="datetime-local" etiquette={t.date} aide={t.dateAide} />
    </Formulaire>
  );
}

const Demarrage = ({ id }: { id: number }) => (
  <Action libelle={t.demarrer} action={() => demarrerMission(id)} reussite={t.demarree} />
);

const Fin = ({ id }: { id: number }) => (
  <ActionConfirmee
    libelle={t.terminer}
    titre={t.terminerTitre}
    texte={t.terminerConfirmation}
    action={() => terminerMission(id)}
    reussite={t.terminee}
  />
);

const Annulation = ({ id }: { id: number }) => (
  <ActionConfirmee
    libelle={t.annulerAction}
    titre={t.annulerTitre}
    texte={t.annulerConfirmation}
    apparence="danger"
    action={() => annulerMissionArtisan(id)}
    reussite={t.annulee}
  />
);
