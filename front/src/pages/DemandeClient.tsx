import { useQuery } from '@tanstack/react-query';
import { annulerDemande, lireDemande, lireOffresRecues, publierDemande } from '../api/demandes';
import type { Demande, OffreRecue } from '../api/schemas';
import { Action, ActionConfirmee } from '../composants/Action';
import { BoiteEtape } from '../composants/BoiteEtape';
import { Chargement, Donnees } from '../composants/Donnees';
import { Icone } from '../composants/Icone';
import { useMetiers } from '../composants/metiers';
import { OffresRecues } from '../composants/OffresRecues';
import { PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { PhotosDemande } from '../composants/PhotosDemande';
import { etapeDemandeClient } from '../composants/prochaineEtape';
import { resumeDemande, sousTitreDemande } from '../composants/resumeDemande';
import { HistoriqueSimple, ResumeDetail, SectionDetail } from '../composants/SectionDetail';
import { pageDecrite } from '../composants/sections';
import { formaterDate } from '../format';
import { textes } from '../textes';

const { demandes: t, detail: titres, offresRecues: o } = textes;

export function DemandeClient() {
  const id = useIdentifiant();
  const metiers = useMetiers().data;
  const requete = useQuery({ queryKey: ['demande', id], queryFn: () => lireDemande(id) });
  const { data } = requete;
  return (
    <PageDetail
      retour={pageDecrite('/demandes')}
      titre={data?.titre ?? t.detail}
      sousTitre={data && data.statut !== 'PUBLIEE' ? sousTitreDemande(data, metiers) : []}
      statut={data?.statut === 'PUBLIEE' ? undefined : data?.statut}
    >
      <Donnees requete={requete}>{(demande) => <Contenu demande={demande} />}</Donnees>
    </PageDetail>
  );
}

/** Publiée : les offres d'abord, la demande sur le côté. Sinon, la page de détail habituelle. */
function Contenu({ demande }: { demande: Demande }) {
  if (demande.statut === 'PUBLIEE') return <OffresEnPremier demande={demande} />;
  return <Detail demande={demande} />;
}

function OffresEnPremier({ demande }: { demande: Demande }) {
  const { enChargement, recues } = usePremieresOffres(demande);
  if (enChargement) return <Chargement />;
  const enAttente = recues.filter((offre) => offre.statut === 'EN_ATTENTE').length;
  return (
    <div className="demande-offres">
      <section aria-labelledby="titre-offres" id="offres">
        <h2 id="titre-offres">{enAttente > 0 ? o.reponses(enAttente) : titres.offres}</h2>
        {enAttente > 0 && <p className="description-page">{o.choisirAide}</p>}
        <OffresRecues demandeId={demande.id} />
      </section>
      <VotreDemande demande={demande} />
    </div>
  );
}

/** Rappel de la demande à côté des offres : texte, photos, date, ville, annulation. */
function VotreDemande({ demande }: { demande: Demande }) {
  return (
    <aside className="votre-demande" aria-labelledby="titre-votre-demande">
      <h2 id="titre-votre-demande">{o.votreDemande}</h2>
      <PhotosDemande demande={demande} discretSiVide />
      <p className="texte-libre">{demande.description}</p>
      <ul className="offre-conditions">
        <li className="avec-icone">
          <Icone nom="calendrier" />
          {o.vers(formaterDate(demande.dateInterventionSouhaitee))}
        </li>
        <li className="avec-icone">
          <Icone nom="lieu" />
          {`${demande.codePostal} ${demande.ville}`}
        </li>
      </ul>
      <Annulation id={demande.id} libelle={o.annulerDemande} apparence="discret" />
    </aside>
  );
}

/** Les offres déjà reçues décident de la prochaine étape. */
function Detail({ demande }: { demande: Demande }) {
  const metiers = useMetiers().data;
  const { enChargement, recues } = usePremieresOffres(demande);
  if (enChargement) return <Chargement />;
  const enAttente = recues.some((offre) => offre.statut === 'EN_ATTENTE');
  return (
    <>
      <BoiteEtape etape={etapeDemandeClient(demande, enAttente)}>
        {() => <Publication id={demande.id} />}
      </BoiteEtape>
      <ResumeDetail lignes={resumeDemande(demande, metiers)} />
      <Probleme demande={demande} />
      {demande.statut !== 'BROUILLON' && <Offres demandeId={demande.id} />}
      <HistoriqueSimple evenements={evenements(demande, recues)} />
    </>
  );
}

/** Même lecture que la première page de la section « Offres ». Un brouillon n'en a pas. */
function usePremieresOffres({ id, statut }: Demande) {
  const publiee = statut !== 'BROUILLON';
  const requete = useQuery({
    queryKey: ['offres-recues', id, 0],
    queryFn: () => lireOffresRecues(id, 0),
    enabled: publiee,
  });
  return { enChargement: publiee && requete.isPending, recues: requete.data?.elements ?? [] };
}

function Probleme({ demande }: { demande: Demande }) {
  const annulable = demande.statut === 'BROUILLON' || demande.statut === 'PUBLIEE';
  return (
    <SectionDetail
      id="description"
      titre={titres.description}
      actions={annulable && <Annulation id={demande.id} />}
    >
      <p className="texte-libre">{demande.description}</p>
      <PhotosDemande demande={demande} />
    </SectionDetail>
  );
}

const Offres = ({ demandeId }: { demandeId: number }) => (
  <SectionDetail id="offres" titre={titres.offres}>
    <OffresRecues demandeId={demandeId} />
  </SectionDetail>
);

const evenements = (demande: Demande, recues: OffreRecue[]) => [
  { date: demande.creeLe, quoi: t.creee, qui: titres.vous },
  ...recues.map(({ creeLe, artisan }) => ({
    date: creeLe,
    quoi: t.offreRecue,
    qui: artisan?.nomAffichage,
  })),
];

const Publication = ({ id }: { id: number }) => (
  <Action libelle={t.publier} action={() => publierDemande(id)} reussite={t.publiee} />
);

interface ProprietesAnnulation {
  id: number;
  libelle?: string;
  apparence?: 'danger' | 'discret';
}

const Annulation = ({
  id,
  libelle = t.annulerAction,
  apparence = 'danger',
}: ProprietesAnnulation) => (
  <ActionConfirmee
    libelle={libelle}
    titre={t.annulerTitre}
    texte={t.annulerConfirmation}
    apparence={apparence}
    action={() => annulerDemande(id)}
    reussite={t.annulee}
  />
);
