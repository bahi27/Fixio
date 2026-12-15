import { z } from 'zod';
import {
  annulerMissionArtisan,
  demarrerMission,
  planifierMission,
  terminerMission,
} from '../api/missions';
import type { Mission } from '../api/schemas';
import { dateHeureFuture } from '../regles';
import { textes } from '../textes';
import { Action, ActionConfirmee } from './Action';
import { ActionFormulaire } from './ActionFormulaire';
import { useAnnoncer } from './annonce';
import type { Apparence } from './Bouton';
import { Champ } from './Champ';
import { Formulaire } from './Formulaire';
import { LienPrincipal } from './LienPrincipal';
import { LienSection } from './LienSection';
import type { ActionArtisan } from './suiteMission';
import { useFormulaire } from './useFormulaire';

const { missions: t, paiement, detail } = textes;
const schemaDate = z.object({ datePlanifiee: dateHeureFuture });

interface Proprietes {
  action: ActionArtisan;
  mission: Mission;
}

/** Action principale de l'artisan. Le serveur refuse ce que l'état de la mission ne permet pas. */
export function ActionMissionArtisan({ action, mission: { id } }: Proprietes) {
  switch (action) {
    case 'PLANIFIER':
      return <Planification id={id} libelle={t.planifier} />;
    case 'COMMENCER':
      return (
        <Action libelle={t.demarrer} action={() => demarrerMission(id)} reussite={t.demarree} />
      );
    case 'TERMINER':
      return <Fin id={id} />;
    case 'ECRIRE':
      return <LienSection section="messages" texte={t.ecrireClient} />;
    case 'ACTIVER_VERSEMENTS':
      return <LienPrincipal vers="/artisan/versements" texte={paiement.activerCompte} />;
    case 'VOIR_VERSEMENT':
      return <LienPrincipal vers={`/artisan/versements/${id}`} texte={detail.voirVersement} />;
    case 'VOIR_DEMANDES':
      return <LienPrincipal vers="/artisan/demandes" texte={textes.artisan.voirDemandes} />;
  }
}

interface Planifier {
  id: number;
  libelle: string;
  apparence?: Apparence;
}

/** Fixe la date d'intervention, ou la change tant que la mission n'a pas commencé. */
export function Planification({ id, libelle, apparence }: Planifier) {
  return (
    <ActionFormulaire libelle={libelle} titre={libelle} apparence={apparence}>
      {(fermer) => <SaisieDate id={id} fermer={fermer} />}
    </ActionFormulaire>
  );
}

function SaisieDate({ id, fermer }: { id: number; fermer: () => void }) {
  const annoncer = useAnnoncer();
  const etat = useFormulaire(schemaDate, async ({ datePlanifiee }) => {
    await planifierMission(id, datePlanifiee);
    fermer();
    annoncer(t.planifieeOk);
  });
  return (
    <Formulaire etat={etat} envoi={t.enregistrerDate}>
      <Champ nom="datePlanifiee" type="datetime-local" etiquette={t.date} aide={t.dateAide} />
    </Formulaire>
  );
}

const Fin = ({ id }: { id: number }) => (
  <ActionConfirmee
    libelle={t.terminer}
    titre={t.terminerTitre}
    texte={t.terminerConfirmation}
    action={() => terminerMission(id)}
    reussite={t.terminee}
  />
);

export const AnnulationArtisan = ({ id }: { id: number }) => (
  <ActionConfirmee
    libelle={t.annulerAction}
    titre={t.annulerTitre}
    texte={t.annulerConfirmation}
    apparence="danger"
    action={() => annulerMissionArtisan(id)}
    reussite={t.annulee}
  />
);
