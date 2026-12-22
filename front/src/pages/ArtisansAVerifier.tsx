import { lireArtisansAVerifier } from '../api/admin';
import type { ArtisanAVerifier } from '../api/schemas';
import { CarteResume } from '../composants/CarteResume';
import { Liste } from '../composants/Liste';
import { useListePaginee } from '../composants/listePaginee';
import { PageDeSection } from '../composants/PageDeSection';
import { SuiteAdmin } from '../composants/SuiteListeVide';
import { formaterDate } from '../format';
import { textes } from '../textes';

const { admin: t } = textes;

export function ArtisansAVerifier() {
  const requete = useListePaginee(['artisans-a-verifier'], lireArtisansAVerifier);
  return (
    <PageDeSection>
      <Liste requete={requete} vide={t.vide} siVide={<SuiteAdmin />} grille>
        {(artisan) => <Carte artisan={artisan} />}
      </Liste>
    </PageDeSection>
  );
}

const Carte = ({ artisan }: { artisan: ArtisanAVerifier }) => (
  <CarteResume
    titre={artisan.nomAffichage}
    lien={`/admin/artisans/${artisan.id}`}
    statut={artisan.statutVerification}
    lignes={[
      [t.annuaire, t.annuaires[artisan.resultatAnnuaire]],
      [t.ville, artisan.villeIntervention],
      [t.inscription, formaterDate(artisan.creeLe)],
    ]}
  />
);
