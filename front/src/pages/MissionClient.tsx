import { useQuery } from '@tanstack/react-query';
import { lireAvisDeLaMission } from '../api/echanges';
import { annulerMissionClient, lireMissionClient } from '../api/missions';
import type { Mission, MissionClient as Detail } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { AvisMission } from '../composants/AvisMission';
import { Confirmation, Payer } from '../composants/BlocPaiement';
import { Chargement, Donnees } from '../composants/Donnees';
import { LienPrincipal } from '../composants/LienPrincipal';
import { LienSection } from '../composants/LienSection';
import { CorpsDetail, PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { reperesMission } from '../composants/ResumeMission';
import { pageDecrite } from '../composants/sections';
import type { SectionDetail } from '../composants/SectionsDetail';
import { sectionsMission } from '../composants/sectionsMission';
import { missionOuverte, suiteClient } from '../composants/suiteMission';
import type { ActionClient } from '../composants/suiteMission';
import { useSuiviPaiement } from '../composants/useSuiviPaiement';
import { textes } from '../textes';

const { missions: t, detail: titres } = textes;

export function MissionClient() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['mission', id], queryFn: () => lireMissionClient(id) });
  const titre = requete.data ? t.titreDetail(requete.data.titreDemande) : t.detail;
  return (
    <PageDetail
      titre={titre}
      parents={[pageDecrite('/missions')]}
      statut={requete.data?.mission.statut}
    >
      <Donnees requete={requete}>{(detail) => <Contenu detail={detail} />}</Donnees>
    </PageDetail>
  );
}

/** Le paiement et l'avis décident de la prochaine étape : elle ne s'affiche qu'une fois connue. */
function Contenu({ detail }: { detail: Detail }) {
  const { mission, adresse, artisanNomAffichage: nom, artisanTelephone: telephone } = detail;
  const { requete: paiement, retour } = useSuiviPaiement('clients', mission.id);
  const { enAttente, avisDonne, section: avis } = useAvis(mission);
  if (paiement.isPending || enAttente) return <Chargement />;
  const [etape, action] = suiteClient({ mission, suivi: paiement.data, retour, avisDonne });
  const ecrire = <LienSection section="messages" texte={t.ecrireArtisan} apparence="secondaire" />;
  const contact = { mission, adresse, role: t.artisan, nom, telephone };
  return (
    <CorpsDetail
      reperes={reperesMission(contact)}
      etape={etape}
      action={<ActionPrincipale action={action} mission={mission} />}
      autresActions={missionOuverte(mission) && action !== 'ECRIRE' && ecrire}
      sections={sectionsMission({ cote: 'clients', contact, paiement, avis })}
      zoneSensible={mission.statut === 'PLANIFIEE' && <Annulation id={mission.id} />}
    />
  );
}

/** Le client donne son avis une fois la mission terminée. */
function useAvis({ id, statut }: Mission) {
  const terminee = statut === 'TERMINEE';
  const requete = useQuery({
    queryKey: ['avis-mission', id],
    queryFn: () => lireAvisDeLaMission(id),
    enabled: terminee,
  });
  const contenu = <AvisMission missionId={id} requete={requete} />;
  const section: SectionDetail = { id: 'avis', titre: titres.avis, contenu };
  return {
    enAttente: terminee && requete.isPending,
    avisDonne: Boolean(requete.data?.avis),
    section: terminee ? section : undefined,
  };
}

function ActionPrincipale({ action, mission }: { action: ActionClient; mission: Mission }) {
  switch (action) {
    case 'PAYER':
      return <Payer mission={mission} />;
    case 'CONFIRMER':
      return <Confirmation missionId={mission.id} />;
    case 'ECRIRE':
      return <LienSection section="messages" texte={t.ecrireArtisan} />;
    case 'NOTER':
      return <LienSection section="avis" texte={t.donnerAvis} />;
    case 'NOUVELLE_DEMANDE':
      return <LienPrincipal vers="/demandes/nouvelle" texte={textes.navigation.deposer} />;
  }
}

const Annulation = ({ id }: { id: number }) => (
  <ActionConfirmee
    libelle={t.annulerAction}
    titre={t.annulerTitre}
    texte={t.annulerConfirmation}
    apparence="danger"
    action={() => annulerMissionClient(id)}
    reussite={t.annulee}
  />
);
