import { useQuery } from '@tanstack/react-query';
import { annulerDemande, lireDemande, lireOffresRecues, publierDemande } from '../api/demandes';
import type { Demande, OffreRecue } from '../api/schemas';
import { Action, ActionConfirmee } from '../composants/Action';
import { Besoin } from '../composants/Besoin';
import { Chargement, Donnees } from '../composants/Donnees';
import { LienPrincipal } from '../composants/LienPrincipal';
import { LienSection } from '../composants/LienSection';
import { OffresRecues } from '../composants/OffresRecues';
import { CorpsDetail, PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { PhotosDemande } from '../composants/PhotosDemande';
import { pageDecrite } from '../composants/sections';
import { sectionHistorique, sectionResume } from '../composants/sectionsCommunes';
import type { SectionDetail } from '../composants/SectionsDetail';
import { suiteDemande } from '../composants/suiteDemande';
import type { ActionDemande } from '../composants/suiteDemande';
import { formaterDate, formaterFourchette } from '../format';
import { textes } from '../textes';

const { demandes: t, detail: titres } = textes;

export function DemandeClient() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['demande', id], queryFn: () => lireDemande(id) });
  const titre = requete.data ? t.titreDetail(requete.data.titre) : t.detail;
  return (
    <PageDetail titre={titre} parents={[pageDecrite('/demandes')]} statut={requete.data?.statut}>
      <Donnees requete={requete}>{(demande) => <Contenu demande={demande} />}</Donnees>
    </PageDetail>
  );
}

/** Les offres déjà reçues décident de la prochaine étape. */
function Contenu({ demande }: { demande: Demande }) {
  const { id, statut } = demande;
  const { enChargement, recues } = usePremieresOffres(demande);
  if (enChargement) return <Chargement />;
  const enAttente = recues.some((offre) => offre.statut === 'EN_ATTENTE');
  const [etape, action] = suiteDemande(demande, enAttente);
  const annulable = statut === 'BROUILLON' || statut === 'PUBLIEE';
  return (
    <CorpsDetail
      reperes={reperes(demande)}
      etape={etape}
      action={<ActionPrincipale action={action} id={id} />}
      sections={sections(demande, recues)}
      zoneSensible={annulable && <Annulation id={id} />}
    />
  );
}

/** Même lecture que la première page de la section « Offres reçues ». Un brouillon n'en a pas. */
function usePremieresOffres({ id, statut }: Demande) {
  const publiee = statut !== 'BROUILLON';
  const requete = useQuery({
    queryKey: ['offres-recues', id, 0],
    queryFn: () => lireOffresRecues(id, 0),
    enabled: publiee,
  });
  return { enChargement: publiee && requete.isPending, recues: requete.data?.elements ?? [] };
}

const reperes = (demande: Demande): [string, string][] => [
  [t.budget, formaterFourchette(demande.budgetMinCentimes, demande.budgetMaxCentimes)],
  [t.dateSouhaitee, formaterDate(demande.dateInterventionSouhaitee)],
  [t.lieu, demande.ville],
];

/** Un brouillon n'a pas d'offre : ses photos, encore modifiables, passent devant. */
function sections(demande: Demande, recues: OffreRecue[]): SectionDetail[] {
  const resume = sectionResume(<Besoin demande={demande} />);
  const contenuPhotos = <PhotosDemande demande={demande} />;
  const photos = { id: 'photos', titre: titres.photos, contenu: contenuPhotos };
  const historique = sectionHistorique(evenements(demande, recues));
  if (demande.statut === 'BROUILLON') return [resume, photos, historique];
  const contenuOffres = <OffresRecues demandeId={demande.id} />;
  const offres = { id: 'offres', titre: titres.offres, contenu: contenuOffres };
  return [resume, offres, historique, photos];
}

const evenements = (demande: Demande, recues: OffreRecue[]) => [
  { date: demande.creeLe, quoi: t.creee, qui: titres.vous },
  ...recues.map(({ creeLe, artisan }) => ({
    date: creeLe,
    quoi: t.offreRecue,
    qui: artisan?.nomAffichage,
  })),
];

function ActionPrincipale({ action, id }: { action: ActionDemande; id: number }) {
  switch (action) {
    case 'PUBLIER':
      return <Action libelle={t.publier} action={() => publierDemande(id)} reussite={t.publiee} />;
    case 'VOIR_OFFRES':
      return <LienSection section="offres" texte={t.voirOffres} />;
    case 'VOIR_MISSIONS':
      return <LienPrincipal vers="/missions" texte={t.voirMissions} />;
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
    action={() => annulerDemande(id)}
    reussite={t.annulee}
  />
);
