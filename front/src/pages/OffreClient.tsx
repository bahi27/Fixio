import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { accepterOffre, lireDemande, lireOffreRecue } from '../api/demandes';
import type { OffreRecue } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { useAnnoncer } from '../composants/annonce';
import { Details } from '../composants/Details';
import { Donnees } from '../composants/Donnees';
import { LienPrincipal } from '../composants/LienPrincipal';
import { Confiance } from '../composants/OffresRecues';
import { CorpsDetail, PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { pageDecrite } from '../composants/sections';
import { sectionHistorique, sectionResume } from '../composants/sectionsCommunes';
import { formaterDate, formaterDuree, formaterPrix, formaterPrixCourt } from '../format';
import { textes } from '../textes';

const { offresRecues: t, demandes, suite } = textes;

const nomArtisan = (offre?: OffreRecue) => offre?.artisan?.nomAffichage ?? t.artisan;

/** Une offre reçue : le client la lit en entier, puis l'accepte. */
export function OffreClient() {
  const demandeId = useIdentifiant();
  const offreId = useIdentifiant('offreId');
  const requete = useQuery({
    queryKey: ['offre-recue', demandeId, offreId],
    queryFn: () => lireOffreRecue(demandeId, offreId),
  });
  return (
    <PageDetail
      titre={t.titreDetail(nomArtisan(requete.data))}
      parents={[pageDecrite('/demandes'), useDemandeParente(demandeId)]}
      statut={requete.data?.statut}
    >
      <Donnees requete={requete}>
        {(offre) => <Contenu offre={offre} demandeId={demandeId} />}
      </Donnees>
    </PageDetail>
  );
}

/** Lien du fil d'Ariane vers les offres de la demande. */
function useDemandeParente(id: number) {
  const { data } = useQuery({ queryKey: ['demande', id], queryFn: () => lireDemande(id) });
  return { chemin: cheminOffres(id), titre: data?.titre ?? demandes.detail };
}

const cheminOffres = (demandeId: number) => `/demandes/${demandeId}#offres`;

interface Proprietes {
  offre: OffreRecue;
  demandeId: number;
}

function Contenu({ offre, demandeId }: Proprietes) {
  return (
    <CorpsDetail
      reperes={[
        [t.prix, formaterPrixCourt(offre.prixProposeCentimes)],
        [t.dureeEstimee, formaterDuree(offre.dureeEstimeeHeures)],
        [t.artisan, nomArtisan(offre)],
      ]}
      etape={suite.offreRecue[offre.statut]}
      action={<ActionPrincipale offre={offre} demandeId={demandeId} />}
      sections={[
        sectionResume(<Resume offre={offre} />),
        sectionHistorique([{ date: offre.creeLe, quoi: t.recue, qui: nomArtisan(offre) }]),
      ]}
    />
  );
}

function Resume({ offre }: { offre: OffreRecue }) {
  const { artisan, description } = offre;
  const lignes: [string, string][] = [[t.valable, formaterDate(offre.dateExpiration)]];
  if (artisan) lignes.push([t.ville, artisan.villeIntervention]);
  if (artisan?.tarifHoraireIndicatifCentimes) {
    lignes.push([t.tarifHoraire, formaterPrixCourt(artisan.tarifHoraireIndicatifCentimes)]);
  }
  if (description) lignes.push([t.message, description]);
  return (
    <>
      {artisan && <Confiance artisan={artisan} />}
      <Details lignes={lignes} />
    </>
  );
}

function ActionPrincipale({ offre, demandeId }: Proprietes) {
  if (offre.statut === 'EN_ATTENTE') return <Acceptation offre={offre} demandeId={demandeId} />;
  if (offre.statut === 'ACCEPTEE') {
    return <LienPrincipal vers="/missions" texte={demandes.voirMissions} />;
  }
  return <LienPrincipal vers={cheminOffres(demandeId)} texte={t.autresOffres} />;
}

function Acceptation({ offre, demandeId }: Proprietes) {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const artisan = nomArtisan(offre);
  const accepter = async () => {
    const { missionId } = await accepterOffre(demandeId, offre.id);
    annoncer(t.acceptee, { chemin: `/missions/${missionId}` });
    await naviguer(`/missions/${missionId}`);
  };
  return (
    <ActionConfirmee
      libelle={t.accepter}
      nomComplet={t.accepterOffre(artisan)}
      titre={t.confirmationTitre}
      texte={t.confirmation(artisan, formaterPrix(offre.prixProposeCentimes))}
      action={accepter}
    />
  );
}
