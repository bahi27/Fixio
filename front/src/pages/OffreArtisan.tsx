import { useQuery } from '@tanstack/react-query';
import { lireMonOffre, retirerOffre } from '../api/artisan';
import type { DemandeArtisan, OffreArtisan as Offre } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { Besoin } from '../composants/Besoin';
import { demandeLisible, useDemandeDisponible } from '../composants/CartesDemandes';
import { Details } from '../composants/Details';
import { Donnees } from '../composants/Donnees';
import { LienPrincipal } from '../composants/LienPrincipal';
import { CorpsDetail, PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { pageDecrite } from '../composants/sections';
import { sectionHistorique, sectionResume } from '../composants/sectionsCommunes';
import type { SectionDetail } from '../composants/SectionsDetail';
import { formaterDate, formaterDuree, formaterPrixCourt } from '../format';
import { textes } from '../textes';

const { artisan: t, offresRecues, detail: titres, demandes, suite } = textes;

/** Une offre envoyée. Le titre de la demande n'est plus lisible une fois l'offre écartée. */
export function OffreArtisan() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['mon-offre', id], queryFn: () => lireMonOffre(id) });
  const offre = requete.data;
  const lisible = Boolean(offre && demandeLisible(offre));
  const demande = useDemandeDisponible(offre?.demandeId ?? 0, lisible).data?.demande;
  return (
    <PageDetail
      titre={titreOffre(offre, demande)}
      parents={[pageDecrite('/artisan/offres')]}
      statut={offre?.statut}
    >
      <Donnees requete={requete}>{(lue) => <Contenu offre={lue} demande={demande} />}</Donnees>
    </PageDetail>
  );
}

function titreOffre(offre?: Offre, demande?: DemandeArtisan): string {
  if (demande) return t.titreOffre(demande.titre);
  return offre ? t.offreSansTitre(offre.demandeId) : t.offre;
}

interface Proprietes {
  offre: Offre;
  demande?: DemandeArtisan;
}

function Contenu({ offre, demande }: Proprietes) {
  const reperes: [string, string][] = [
    [offresRecues.prix, formaterPrixCourt(offre.prixProposeCentimes)],
    [offresRecues.valable, formaterDate(offre.dateExpiration)],
  ];
  if (demande) reperes.push([demandes.lieu, demande.ville]);
  return (
    <CorpsDetail
      reperes={reperes}
      etape={suite.offreArtisan[offre.statut]}
      action={<ActionPrincipale offre={offre} />}
      sections={sections(offre, demande)}
      zoneSensible={offre.statut === 'EN_ATTENTE' && <Retrait offre={offre} />}
    />
  );
}

function sections(offre: Offre, demande?: DemandeArtisan): SectionDetail[] {
  const besoin = demande && {
    id: 'demande',
    titre: titres.demande,
    contenu: <Besoin demande={demande} />,
  };
  return [
    sectionResume(<Resume offre={offre} />),
    ...(besoin ? [besoin] : []),
    sectionHistorique([{ date: offre.creeLe, quoi: t.envoyee, qui: titres.vous }]),
  ];
}

function Resume({ offre }: { offre: Offre }) {
  const lignes: [string, string][] = [
    [offresRecues.prix, formaterPrixCourt(offre.prixProposeCentimes)],
    [offresRecues.dureeEstimee, formaterDuree(offre.dureeEstimeeHeures)],
  ];
  if (offre.description) lignes.push([t.message, offre.description]);
  return <Details lignes={lignes} />;
}

function ActionPrincipale({ offre: { statut, demandeId } }: { offre: Offre }) {
  if (statut === 'EN_ATTENTE') {
    return <LienPrincipal vers={`/artisan/demandes/${demandeId}`} texte={titres.voirDemande} />;
  }
  return statut === 'ACCEPTEE' ? (
    <LienPrincipal vers="/artisan/missions" texte={demandes.voirMissions} />
  ) : (
    <LienPrincipal vers="/artisan/demandes" texte={t.voirDemandes} />
  );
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
