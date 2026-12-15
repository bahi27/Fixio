import { lireMissionsArtisan } from '../api/missions';
import { ListeMissions } from '../composants/ListeMissions';
import { LienVers } from '../composants/SuiteListeVide';
import { textes } from '../textes';

export function MissionsArtisan() {
  return (
    <ListeMissions
      chemin="/artisan/missions"
      lire={lireMissionsArtisan}
      vide={textes.missions.videArtisan}
      siVide={<LienVers chemin="/artisan/offres" texte={textes.missions.voirOffres} />}
    />
  );
}
