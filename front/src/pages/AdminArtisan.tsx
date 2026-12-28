import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import {
  approuverArtisan,
  cheminDocument,
  lireArtisan,
  lireDocumentsArtisan,
  refuserArtisan,
} from '../api/admin';
import type { Metiers } from '../api/metiers';
import type { ArtisanAVerifier, DocumentVerification } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { ActionMotif } from '../composants/ActionMotif';
import { BoiteEtape } from '../composants/BoiteEtape';
import { Donnees } from '../composants/Donnees';
import { HistoriqueAdmin } from '../composants/HistoriqueAdmin';
import { nomMetier, useMetiers } from '../composants/metiers';
import { EtatVide } from '../composants/Liste';
import { PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { ARTISAN_ADMIN } from '../composants/prochaineEtape';
import { ResumeDetail, SectionDetail } from '../composants/SectionDetail';
import { pageDecrite } from '../composants/sections';
import { formaterDate } from '../format';
import { textes } from '../textes';

const { admin: t, detail: titres } = textes;

/** Profil d'un artisan à vérifier : l'annuaire, les documents, puis la décision. */
export function AdminArtisan() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['artisan-admin', id], queryFn: () => lireArtisan(id) });
  const artisan = requete.data;
  return (
    <PageDetail
      retour={pageDecrite('/admin/artisans')}
      titre={artisan?.nomAffichage ?? t.verification}
      sousTitre={artisan ? [t.profil, artisan.villeIntervention, formaterDate(artisan.creeLe)] : []}
      statut={artisan?.statutVerification}
    >
      <Donnees requete={requete}>{(lu) => <Contenu artisan={lu} />}</Donnees>
    </PageDetail>
  );
}

interface Proprietes {
  artisan: ArtisanAVerifier;
}

function Contenu({ artisan }: Proprietes) {
  const metiers = useMetiers().data;
  return (
    <>
      <BoiteEtape etape={ARTISAN_ADMIN[artisan.statutVerification]}>
        {() => <Approbation artisan={artisan} />}
      </BoiteEtape>
      <ResumeDetail lignes={resume(artisan, metiers)} actions={<LienCompte artisan={artisan} />} />
      <Dossier artisan={artisan} />
      <HistoriqueAdmin
        cible="PROFIL_ARTISAN"
        cibleId={artisan.id}
        creation={{ date: artisan.creeLe, quoi: t.profilCree, qui: t.roles.ARTISAN }}
      />
    </>
  );
}

const resume = (artisan: ArtisanAVerifier, metiers?: Metiers): [string, string][] => [
  [t.siret, artisan.numeroSiret],
  [t.metiers, metiersDe(artisan, metiers)],
  [t.annuaire, t.annuaires[artisan.resultatAnnuaire]],
  [t.ville, artisan.villeIntervention],
  [t.inscription, formaterDate(artisan.creeLe)],
];

/** La précision d'un artisan qui a choisi Autre remplace ce mot : l'administrateur la lit ici. */
const metiersDe = (artisan: ArtisanAVerifier, metiers?: Metiers) =>
  artisan.specialites
    .map(({ specialiteId, precisionMetier }) => nomMetier(metiers, specialiteId, precisionMetier))
    .join(', ') || '—';

/** Le SIRET est ici ; l'e-mail et le téléphone sont sur la fiche du compte, journalisée. */
const LienCompte = ({ artisan }: Proprietes) => (
  <Link to={`/admin/comptes/${artisan.utilisateurId}`} className="bouton bouton-secondaire">
    {t.voirCompte}
  </Link>
);

/** Le refus suit les documents : c'est après les avoir lus qu'on refuse. */
function Dossier({ artisan }: Proprietes) {
  const aDecider = artisan.statutVerification === 'EN_ATTENTE';
  return (
    <>
      {artisan.description && (
        <SectionDetail id="presentation" titre={textes.profil.description}>
          <p className="texte-libre">{artisan.description}</p>
        </SectionDetail>
      )}
      <SectionDetail
        id="documents"
        titre={titres.documents}
        actions={aDecider && <Refus artisan={artisan} />}
      >
        <Documents profilId={artisan.id} />
      </SectionDetail>
    </>
  );
}

/** Liens de téléchargement : chaque lecture d'un document est inscrite au journal. */
function Documents({ profilId }: { profilId: number }) {
  const requete = useQuery({
    queryKey: ['documents-artisan', profilId],
    queryFn: () => lireDocumentsArtisan(profilId),
  });
  return (
    <Donnees requete={requete}>
      {(documents) => <LiensDocuments profilId={profilId} documents={documents} />}
    </Donnees>
  );
}

interface Liens {
  profilId: number;
  documents: DocumentVerification[];
}

function LiensDocuments({ profilId, documents }: Liens) {
  if (documents.length === 0) return <EtatVide texte={t.sansDocument} />;
  return (
    <ul className="liste-documents">
      {documents.map(({ id, nomFichier, assurance }) => (
        <li key={id}>
          <a href={cheminDocument(profilId, id)} download aria-label={t.telecharger(nomFichier)}>
            {assurance ? t.attestation(nomFichier) : nomFichier}
          </a>
        </li>
      ))}
    </ul>
  );
}

const Approbation = ({ artisan: { id, nomAffichage } }: Proprietes) => (
  <ActionConfirmee
    libelle={t.approuver}
    nomComplet={t.approuverNom(nomAffichage)}
    titre={t.approuverTitre(nomAffichage)}
    texte={t.approuverConfirmation}
    action={() => approuverArtisan(id)}
    reussite={t.approuve(nomAffichage)}
  />
);

const Refus = ({ artisan: { id, nomAffichage } }: Proprietes) => (
  <ActionMotif
    libelle={t.refuser}
    nomComplet={t.refuserNom(nomAffichage)}
    titre={t.refuserTitre(nomAffichage)}
    texte={t.refuserConfirmation}
    etiquette={t.motifRefus}
    obligatoire
    apparence="secondaire"
    action={(motif) => refuserArtisan(id, motif ?? '')}
    reussite={t.refuse(nomAffichage)}
  />
);
