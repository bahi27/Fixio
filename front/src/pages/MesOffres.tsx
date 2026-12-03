import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireMesOffres, retirerOffre } from '../api/artisan';
import type { OffreArtisan } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { Liste } from '../composants/Liste';
import { Page } from '../composants/Page';
import { usePage } from '../composants/parametres';
import { Statut } from '../composants/Statut';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';

const { artisan: t, offresRecues } = textes;

export function MesOffres() {
  const page = usePage();
  const requete = useQuery({
    queryKey: ['mes-offres', page],
    queryFn: () => lireMesOffres(page),
    placeholderData: keepPreviousData,
  });
  return (
    <Page titre={t.offresTitre}>
      <Liste requete={requete} vide={t.offresVide}>
        {(offre) => <Offre offre={offre} />}
      </Liste>
    </Page>
  );
}

function Offre({ offre }: { offre: OffreArtisan }) {
  const enAttente = offre.statut === 'EN_ATTENTE';
  const titre = t.offreSurDemande(offre.demandeId);
  return (
    <>
      <div className="ligne-titre">
        <h2>
          {enAttente ? <Link to={`/artisan/demandes/${offre.demandeId}`}>{titre}</Link> : titre}
        </h2>
        <Statut valeur={offre.statut} />
      </div>
      <p className="prix">{formaterPrix(offre.prixProposeCentimes)}</p>
      <p className="texte-libre">{offre.description}</p>
      <p className="discret">{offresRecues.valableJusquau(formaterDate(offre.dateExpiration))}</p>
      {enAttente && <Retrait offre={offre} />}
    </>
  );
}

function Retrait({ offre }: { offre: OffreArtisan }) {
  return (
    <ActionConfirmee
      libelle={t.retirer}
      nomComplet={t.retirerOffre(offre.demandeId)}
      titre={t.retirerTitre}
      texte={t.retirerConfirmation}
      apparence="danger"
      action={() => retirerOffre(offre.id)}
      reussite={t.retiree}
    />
  );
}
