import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireMonOffre, retirerOffre } from '../api/artisan';
import type { DemandeArtisan, OffreArtisan as Offre } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { BoiteEtape } from '../composants/BoiteEtape';
import { demandeLisible, useDemandeDisponible } from '../composants/CartesDemandes';
import { Donnees } from '../composants/Donnees';
import { PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { OFFRE_ARTISAN } from '../composants/prochaineEtape';
import { HistoriqueSimple, ResumeDetail, SectionDetail } from '../composants/SectionDetail';
import { pageDecrite } from '../composants/sections';
import { formaterDate, formaterDuree, formaterPrix } from '../format';
import { textes } from '../textes';

const { artisan: t, offresRecues, detail: titres, demandes } = textes;

/** Une offre envoyée. Le titre de la demande n'est plus lisible une fois l'offre écartée. */
export function OffreArtisan() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['mon-offre', id], queryFn: () => lireMonOffre(id) });
  const offre = requete.data;
  const lisible = Boolean(offre && demandeLisible(offre));
  const demande = useDemandeDisponible(offre?.demandeId ?? 0, lisible).data?.demande;
  return (
    <PageDetail
      retour={pageDecrite('/artisan/offres')}
      titre={demande?.titre ?? (offre ? t.offreSansTitre(offre.demandeId) : t.offre)}
      sousTitre={sousTitre(offre, demande)}
      statut={offre?.statut}
    >
      <Donnees requete={requete}>{(lue) => <Contenu offre={lue} demande={demande} />}</Donnees>
    </PageDetail>
  );
}

const sousTitre = (offre?: Offre, demande?: DemandeArtisan) => [
  titres.votreOffre,
  ...(demande ? [demande.ville] : []),
  ...(offre ? [t.envoyeeLe(formaterDate(offre.creeLe))] : []),
];

interface Proprietes {
  offre: Offre;
  demande?: DemandeArtisan;
}

function Contenu({ offre, demande }: Proprietes) {
  return (
    <>
      <BoiteEtape etape={OFFRE_ARTISAN[offre.statut]} />
      <ResumeDetail lignes={resume(offre, demande)} />
      {demande && (
        <SectionDetail
          id="description"
          titre={titres.description}
          actions={<VoirDemande id={demande.id} />}
        >
          <p className="texte-libre">{demande.description}</p>
        </SectionDetail>
      )}
      <MonOffre offre={offre} />
      <HistoriqueSimple evenements={[{ date: offre.creeLe, quoi: t.envoyee, qui: titres.vous }]} />
    </>
  );
}

/** Les photos du client sont sur la page de sa demande. */
const VoirDemande = ({ id }: { id: number }) => (
  <Link to={`/artisan/demandes/${id}`} className="bouton bouton-secondaire">
    {titres.voirDemande}
  </Link>
);

const MonOffre = ({ offre }: { offre: Offre }) => (
  <SectionDetail
    id="offre"
    titre={titres.votreOffre}
    actions={offre.statut === 'EN_ATTENTE' && <Retrait offre={offre} />}
  >
    <p className="texte-libre">{offre.description ?? t.sansMessage}</p>
  </SectionDetail>
);

function resume(offre: Offre, demande?: DemandeArtisan): [string, string][] {
  const travaux: [string, string][] = demande
    ? [
        [demandes.dateSouhaitee, formaterDate(demande.dateInterventionSouhaitee)],
        [demandes.lieu, `${demande.codePostal} ${demande.ville}`],
      ]
    : [];
  return [
    [offresRecues.prix, formaterPrix(offre.prixProposeCentimes)],
    [offresRecues.dureeEstimee, formaterDuree(offre.dureeEstimeeHeures)],
    [offresRecues.valable, formaterDate(offre.dateExpiration)],
    ...travaux,
  ];
}

const Retrait = ({ offre }: { offre: Offre }) => (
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
