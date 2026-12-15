import { lireMissionsClient } from '../api/missions';
import { ListeMissions } from '../composants/ListeMissions';
import { LienVers } from '../composants/SuiteListeVide';
import { textes } from '../textes';

export function MissionsClient() {
  return (
    <ListeMissions
      chemin="/missions"
      lire={lireMissionsClient}
      vide={textes.missions.videClient}
      siVide={<LienVers chemin="/demandes" texte={textes.offresRecues.voirDemandes} />}
    />
  );
}
