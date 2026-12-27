import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { accepterOffre, lireDemande, lireOffreRecue } from '../api/demandes';
import type { OffreRecue } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { useAnnoncer } from '../composants/annonce';
import { BoiteEtape } from '../composants/BoiteEtape';
import { Donnees } from '../composants/Donnees';
import { Confiance } from '../composants/OffresRecues';
import { MoyensPaiement } from '../composants/PaiementDirect';
import { PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { OFFRE_CLIENT } from '../composants/prochaineEtape';
import { HistoriqueSimple, ResumeDetail, SectionDetail } from '../composants/SectionDetail';
import { formaterDate, formaterDuree, formaterPrix } from '../format';
import { textes } from '../textes';

const { offresRecues: t, demandes, detail } = textes;

const nomArtisan = (offre?: OffreRecue) => offre?.artisan?.nomAffichage ?? t.artisan;

/** Une offre reçue : le client la lit en entier, puis l'accepte. */
export function OffreClient() {
  const demandeId = useIdentifiant();
  const offreId = useIdentifiant('offreId');
  const requete = useOffreRecue(demandeId, offreId);
  const { data } = requete;
  return (
    <PageDetail
      retour={useDemandeParente(demandeId)}
      titre={t.titreDetail(nomArtisan(data))}
      sousTitre={data ? sousTitre(data) : []}
      statut={data?.statut}
    >
      <Donnees requete={requete}>
        {(offre) => <Contenu offre={offre} demandeId={demandeId} />}
      </Donnees>
    </PageDetail>
  );
}

const useOffreRecue = (demandeId: number, offreId: number) =>
  useQuery({
    queryKey: ['offre-recue', demandeId, offreId],
    queryFn: () => lireOffreRecue(demandeId, offreId),
  });

const sousTitre = ({ artisan, dateExpiration }: OffreRecue) => [
  detail.offre,
  ...(artisan ? [artisan.villeIntervention] : []),
  t.valableJusquau(formaterDate(dateExpiration)),
];

/** On revient aux offres de la demande, pour les comparer. */
function useDemandeParente(id: number) {
  const { data } = useQuery({ queryKey: ['demande', id], queryFn: () => lireDemande(id) });
  return { chemin: `/demandes/${id}#offres`, titre: data?.titre ?? demandes.detail };
}

interface Proprietes {
  offre: OffreRecue;
  demandeId: number;
}

function Contenu({ offre, demandeId }: Proprietes) {
  return (
    <>
      <BoiteEtape etape={OFFRE_CLIENT[offre.statut]}>
        {() => <Acceptation offre={offre} demandeId={demandeId} />}
      </BoiteEtape>
      <ResumeDetail lignes={resume(offre)} />
      <Message offre={offre} />
      <HistoriqueSimple
        evenements={[{ date: offre.creeLe, quoi: t.recue, qui: nomArtisan(offre) }]}
      />
    </>
  );
}

const Message = ({ offre: { artisan, description } }: { offre: OffreRecue }) => (
  <SectionDetail id="offre" titre={detail.offreArtisan}>
    {artisan && (
      <p>
        <Confiance artisan={artisan} />
      </p>
    )}
    <p className="texte-libre">{description ?? t.sansMessage}</p>
    {artisan && <MoyensPaiement moyens={artisan.moyensPaiement} />}
  </SectionDetail>
);

function resume(offre: OffreRecue): [string, string][] {
  const tarif = offre.artisan?.tarifHoraireIndicatifCentimes;
  return [
    [t.prix, formaterPrix(offre.prixProposeCentimes)],
    [t.dureeEstimee, formaterDuree(offre.dureeEstimeeHeures)],
    [t.valable, formaterDate(offre.dateExpiration)],
    ...(offre.artisan ? [[t.ville, offre.artisan.villeIntervention] as [string, string]] : []),
    ...(tarif ? [[t.tarifHoraire, formaterPrix(tarif)] as [string, string]] : []),
  ];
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
