import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { lireArtisansAVerifier, verifierArtisan } from '../api/admin';
import type { ArtisanAVerifier } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { Avatar } from '../composants/Avatar';
import { Details } from '../composants/Details';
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
      <Details
        lignes={[
          [t.siret, artisan.numeroSiret],
          [t.ville, artisan.villeIntervention],
          [t.inscription, formaterDate(artisan.creeLe)],
        ]}
      />
      {artisan.description && <p className="offre-message texte-libre">{artisan.description}</p>}
      <div className="actions actions-egales">
        <Approbation artisan={artisan} />
        <Refus artisan={artisan} />
      </div>
    </article>
  );
}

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

function Approbation({ artisan: { id, nomAffichage } }: { artisan: ArtisanAVerifier }) {
  return (
    <ActionConfirmee
      libelle={t.approuver}
      nomComplet={t.approuverNom(nomAffichage)}
      titre={t.approuverTitre(nomAffichage)}
      texte={t.approuverConfirmation}
      action={() => verifierArtisan(id, 'VERIFIE')}
      reussite={t.approuve(nomAffichage)}
    />
  );
}

function Refus({ artisan: { id, nomAffichage } }: { artisan: ArtisanAVerifier }) {
  return (
    <ActionConfirmee
      libelle={t.refuser}
      nomComplet={t.refuserNom(nomAffichage)}
      titre={t.refuserTitre(nomAffichage)}
      texte={t.refuserConfirmation}
      apparence="danger"
      action={() => verifierArtisan(id, 'REFUSE')}
      reussite={t.refuse(nomAffichage)}
    />
  );
}
