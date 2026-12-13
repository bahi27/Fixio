import { keepPreviousData, useQuery } from '@tanstack/react-query';
import {
  approuverArtisan,
  cheminDocument,
  lireArtisansAVerifier,
  lireDocumentsArtisan,
  refuserArtisan,
} from '../api/admin';
import type { ArtisanAVerifier, DocumentVerification } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { ActionMotif } from '../composants/ActionMotif';
import { Avatar } from '../composants/Avatar';
import { Details } from '../composants/Details';
import { Donnees } from '../composants/Donnees';
import { Liste } from '../composants/Liste';
import { Page } from '../composants/Page';
import { usePage } from '../composants/parametres';
import { Statut } from '../composants/Statut';
import { formaterDate } from '../format';
import { textes } from '../textes';

const { admin: t } = textes;

export function ArtisansAVerifier() {
  const page = usePage();
  const requete = useQuery({
    queryKey: ['artisans-a-verifier', page],
    queryFn: () => lireArtisansAVerifier(page),
    placeholderData: keepPreviousData,
  });
  return (
    <Page titre={t.titre}>
      <Liste requete={requete} vide={t.vide} grille>
        {(artisan) => <Artisan artisan={artisan} />}
      </Liste>
    </Page>
  );
}

function Artisan({ artisan }: { artisan: ArtisanAVerifier }) {
  return (
    <article className="offre">
      <Identite artisan={artisan} />
      <Details lignes={lignes(artisan)} />
      {artisan.description && <p className="offre-message texte-libre">{artisan.description}</p>}
      <Documents profilId={artisan.id} />
      <div className="actions actions-egales">
        <Approbation artisan={artisan} />
        <Refus artisan={artisan} />
      </div>
    </article>
  );
}

const lignes = (artisan: ArtisanAVerifier): [string, string][] => [
  [t.siret, artisan.numeroSiret],
  [t.annuaire, t.annuaires[artisan.resultatAnnuaire]],
  [t.ville, artisan.villeIntervention],
  [t.inscription, formaterDate(artisan.creeLe)],
];

function Identite({ artisan }: { artisan: ArtisanAVerifier }) {
  return (
    <div className="offre-artisan">
      <Avatar nom={artisan.nomAffichage} />
      <div>
        <h2>{artisan.nomAffichage}</h2>
        <Statut valeur={artisan.statutVerification} />
      </div>
    </div>
  );
}

/** Liens de téléchargement : chaque lecture d'un document est inscrite au journal. */
function Documents({ profilId }: { profilId: number }) {
  const requete = useQuery({
    queryKey: ['documents-artisan', profilId],
    queryFn: () => lireDocumentsArtisan(profilId),
  });
  return (
    <div>
      <h3>{t.documents}</h3>
      <Donnees requete={requete}>
        {(documents) => <LiensDocuments profilId={profilId} documents={documents} />}
      </Donnees>
    </div>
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

function Approbation({ artisan: { id, nomAffichage } }: { artisan: ArtisanAVerifier }) {
  return (
    <ActionConfirmee
      libelle={t.approuver}
      nomComplet={t.approuverNom(nomAffichage)}
      titre={t.approuverTitre(nomAffichage)}
      texte={t.approuverConfirmation}
      action={() => approuverArtisan(id)}
      reussite={t.approuve(nomAffichage)}
    />
  );
}

function Refus({ artisan: { id, nomAffichage } }: { artisan: ArtisanAVerifier }) {
  return (
    <ActionMotif
      libelle={t.refuser}
      nomComplet={t.refuserNom(nomAffichage)}
      titre={t.refuserTitre(nomAffichage)}
      texte={t.refuserConfirmation}
      etiquette={t.motifRefus}
      obligatoire
      apparence="danger"
      action={(motif) => refuserArtisan(id, motif ?? '')}
      reussite={t.refuse(nomAffichage)}
    />
  );
}
