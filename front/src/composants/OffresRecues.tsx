import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { accepterOffre, lireOffresRecues } from '../api/demandes';
import type { OffreRecue } from '../api/schemas';
import { formaterDate, formaterDuree, formaterPrix } from '../format';
import { textes } from '../textes';
import { ActionConfirmee } from './Action';
import { useAnnoncer } from './annonce';
import { Liste } from './Liste';
import { usePage } from './parametres';
import { Statut } from './Statut';

const { offresRecues: t } = textes;

export function OffresRecues({ demandeId }: { demandeId: number }) {
  const page = usePage();
  const requete = useQuery({
    queryKey: ['offres-recues', demandeId, page],
    queryFn: () => lireOffresRecues(demandeId, page),
  });
  return (
    <section>
      <h2>{t.titre}</h2>
      <Liste requete={requete} vide={t.vide}>
        {(offre) => <Offre offre={offre} demandeId={demandeId} />}
      </Liste>
    </section>
  );
}

function Offre({ offre, demandeId }: { offre: OffreRecue; demandeId: number }) {
  return (
    <>
      <div className="ligne-titre">
        <h3>{offre.artisan?.nomAffichage ?? t.artisan}</h3>
        <Statut valeur={offre.statut} />
      </div>
      <p className="prix">{formaterPrix(offre.prixProposeCentimes)}</p>
      <p className="texte-libre">{offre.description}</p>
      <Conditions offre={offre} />
      {offre.statut === 'EN_ATTENTE' && <Acceptation offre={offre} demandeId={demandeId} />}
    </>
  );
}

function Conditions({ offre }: { offre: OffreRecue }) {
  const tarif = offre.artisan?.tarifHoraireIndicatifCentimes;
  return (
    <ul className="liste discret">
      <li>{t.duree(formaterDuree(offre.dureeEstimeeHeures))}</li>
      {tarif && <li>{t.tarif(formaterPrix(tarif))}</li>}
      <li>{t.valableJusquau(formaterDate(offre.dateExpiration))}</li>
    </ul>
  );
}

function Acceptation({ offre, demandeId }: { offre: OffreRecue; demandeId: number }) {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const artisan = offre.artisan?.nomAffichage ?? t.artisan;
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
