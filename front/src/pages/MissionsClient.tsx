import { lireMissionsClient } from '../api/missions';
import { ListeMissions } from '../composants/ListeMissions';
import { textes } from '../textes';

export function MissionsClient() {
  return (
    <ListeMissions chemin="/missions" lire={lireMissionsClient} vide={textes.missions.videClient} />
  );
}
