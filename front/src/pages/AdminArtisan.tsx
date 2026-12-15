import { useQuery } from '@tanstack/react-query';
import {
  approuverArtisan,
  cheminDocument,
  lireArtisan,
  lireDocumentsArtisan,
  refuserArtisan,
} from '../api/admin';
import type { ArtisanAVerifier, DocumentVerification } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { ActionMotif } from '../composants/ActionMotif';
import { Details } from '../composants/Details';
import { Donnees } from '../composants/Donnees';
import { LienPrincipal } from '../composants/LienPrincipal';
import { CorpsDetail, PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { pageDecrite } from '../composants/sections';
import { sectionJournal, sectionResume } from '../composants/sectionsCommunes';
import { formaterDate } from '../format';
import { textes } from '../textes';

const { admin: t, detail: titres, suite } = textes;

/** Profil d'un artisan à vérifier : l'annuaire, les documents, puis la décision. */
export function AdminArtisan() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['artisan-admin', id], queryFn: () => lireArtisan(id) });
  const artisan = requete.data;
  return (
    <PageDetail
      titre={artisan ? t.titreDetail(artisan.nomAffichage) : t.verification}
      parents={[pageDecrite('/admin/artisans')]}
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
  const aDecider = artisan.statutVerification === 'EN_ATTENTE';
  const revenir = <LienPrincipal vers="/admin/artisans" texte={t.voirLesAutres} />;
  return (
    <CorpsDetail
      reperes={[
        [t.annuaire, t.annuaires[artisan.resultatAnnuaire]],
        [t.inscription, formaterDate(artisan.creeLe)],
        [t.ville, artisan.villeIntervention],
      ]}
      etape={suite.artisan[artisan.statutVerification]}
      action={aDecider ? <Approbation artisan={artisan} /> : revenir}
      autresActions={aDecider && <Refus artisan={artisan} />}
      sections={sections(artisan)}
    />
  );
}

const sections = (artisan: ArtisanAVerifier) => [
  sectionResume(<Resume artisan={artisan} />),
  { id: 'documents', titre: titres.documents, contenu: <Documents profilId={artisan.id} /> },
  sectionJournal({
    cible: 'PROFIL_ARTISAN',
    cibleId: artisan.id,
    creation: { date: artisan.creeLe, quoi: t.profilCree, qui: t.roles.ARTISAN },
  }),
];

function Resume({ artisan }: Proprietes) {
  return (
    <>
      {artisan.description && <p className="texte-libre">{artisan.description}</p>}
      <Details
        lignes={[
          [t.siret, artisan.numeroSiret],
          [t.annuaire, t.annuaires[artisan.resultatAnnuaire]],
          [t.ville, artisan.villeIntervention],
        ]}
      />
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
  if (documents.length === 0) return <p className="vide">{t.sansDocument}</p>;
  return (
    <ul className="liste-documents">
      {documents.map(({ id, nomFichier }) => (
        <li key={id}>
          <a href={cheminDocument(profilId, id)} download aria-label={t.telecharger(nomFichier)}>
            {nomFichier}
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
