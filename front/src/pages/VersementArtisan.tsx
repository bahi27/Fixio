import { useQuery } from '@tanstack/react-query';
import { lireMissionArtisan } from '../api/missions';
import type { Versement } from '../api/schemas';
import { lireVersement } from '../api/versements';
import { Details } from '../composants/Details';
import { Donnees } from '../composants/Donnees';
import { dates } from '../composants/historiqueMission';
import { LienPrincipal } from '../composants/LienPrincipal';
import { CorpsDetail, PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { pageDecrite } from '../composants/sections';
import { sectionHistorique, sectionResume } from '../composants/sectionsCommunes';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';

const { versements: t, paiement, detail: titres, missions } = textes;

/** Argent d'une mission : ce que le client a payé, la commission, ce que l'artisan reçoit. */
export function VersementArtisan() {
  const id = useIdentifiant('missionId');
  const requete = useQuery({ queryKey: ['mon-versement', id], queryFn: () => lireVersement(id) });
  return (
    <PageDetail
      titre={useTitreVersement(id)}
      parents={[pageDecrite('/artisan/versements')]}
      statut={requete.data?.statut}
    >
      <Donnees requete={requete}>{(versement) => <Contenu versement={versement} />}</Donnees>
    </PageDetail>
  );
}

/** Le versement ne donne que le numéro de la mission : la mission donne le titre des travaux. */
function useTitreVersement(id: number) {
  const { data } = useQuery({ queryKey: ['mission', id], queryFn: () => lireMissionArtisan(id) });
  return data ? t.titreDetail(data.titreDemande) : t.detail;
}

function Contenu({ versement }: { versement: Versement }) {
  return (
    <CorpsDetail
      reperes={[
        [t.net, formaterPrix(versement.montantNetCentimes)],
        [t.creeLe, formaterDate(versement.creeLe)],
      ]}
      etape={paiement.versementArtisan[versement.statut]}
      action={<ActionPrincipale versement={versement} />}
      sections={[
        sectionResume(<Calcul versement={versement} />),
        sectionHistorique(evenements(versement)),
      ]}
    />
  );
}

function ActionPrincipale({ versement: { statut, missionId } }: { versement: Versement }) {
  if (statut === 'EN_ATTENTE_COMPTE') {
    return <LienPrincipal vers="/artisan/versements" texte={paiement.activerCompte} />;
  }
  return <LienPrincipal vers={`/artisan/missions/${missionId}`} texte={titres.voirMission} />;
}

const Calcul = ({ versement }: { versement: Versement }) => (
  <Details
    lignes={[
      [t.brut, formaterPrix(versement.montantBrutCentimes)],
      [t.commission, formaterPrix(versement.commissionCentimes)],
      [t.net, formaterPrix(versement.montantNetCentimes)],
    ]}
  />
);

const evenements = ({ creeLe, clotureLe, statut }: Versement) =>
  dates([
    [creeLe, t.confirmee, missions.client],
    [clotureLe, statut === 'ANNULE' ? t.annule : t.effectue],
  ]);
