import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireMissionArtisan } from '../api/missions';
import type { Versement } from '../api/schemas';
import { lireVersement } from '../api/versements';
import { BoiteEtape } from '../composants/BoiteEtape';
import { Donnees } from '../composants/Donnees';
import { dates } from '../composants/historiqueMission';
import { PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { VERSEMENT_ARTISAN } from '../composants/prochaineEtape';
import { HistoriqueSimple, ResumeDetail } from '../composants/SectionDetail';
import { pageDecrite } from '../composants/sections';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';

const { versements: t, detail: titres, missions } = textes;

/** Argent d'une mission : ce que le client a payé, la commission, ce que l'artisan reçoit. */
export function VersementArtisan() {
  const id = useIdentifiant('missionId');
  const requete = useQuery({ queryKey: ['mon-versement', id], queryFn: () => lireVersement(id) });
  const mission = useMission(id);
  const { data } = requete;
  return (
    <PageDetail
      retour={pageDecrite('/artisan/versements')}
      titre={mission?.titreDemande ?? t.detail}
      sousTitre={[
        t.detail,
        ...(mission ? [mission.mission.ville] : []),
        ...(data ? [formaterDate(data.creeLe)] : []),
      ]}
      statut={data?.statut}
    >
      <Donnees requete={requete}>{(versement) => <Contenu versement={versement} />}</Donnees>
    </PageDetail>
  );
}

/** Le versement ne donne que le numéro de la mission : la mission donne le titre des travaux. */
const useMission = (id: number) =>
  useQuery({ queryKey: ['mission', id], queryFn: () => lireMissionArtisan(id) }).data;

function Contenu({ versement }: { versement: Versement }) {
  return (
    <>
      <BoiteEtape etape={VERSEMENT_ARTISAN[versement.statut]} />
      <ResumeDetail
        lignes={resume(versement)}
        actions={
          <Link
            to={`/artisan/missions/${versement.missionId}`}
            className="bouton bouton-secondaire"
          >
            {titres.voirMission}
          </Link>
        }
      />
      <HistoriqueSimple evenements={evenements(versement)} />
    </>
  );
}

const resume = (versement: Versement): [string, string][] => [
  [t.brut, formaterPrix(versement.montantBrutCentimes)],
  [t.commission, formaterPrix(versement.commissionCentimes)],
  [t.net, formaterPrix(versement.montantNetCentimes)],
  [t.creeLe, formaterDate(versement.creeLe)],
];

const evenements = ({ creeLe, clotureLe, statut }: Versement) =>
  dates([
    [creeLe, t.confirmee, missions.client],
    [clotureLe, statut === 'ANNULE' ? t.annule : t.effectue],
  ]);
