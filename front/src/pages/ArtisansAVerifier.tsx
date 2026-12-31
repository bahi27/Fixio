import { lireArtisansAVerifier } from '../api/admin';
import type { Metiers } from '../api/metiers';
import type { ArtisanAVerifier } from '../api/schemas';
import { CarteResume } from '../composants/CarteResume';
import { Liste } from '../composants/Liste';
import { useListePaginee } from '../composants/listePaginee';
import { nomsMetiers, useMetiers } from '../composants/metiers';
import { PageDeSection } from '../composants/PageDeSection';
import { SuiteAdmin } from '../composants/SuiteListeVide';
import { formaterDate } from '../format';
import { textes } from '../textes';

const { admin: t } = textes;

export function ArtisansAVerifier() {
  const requete = useListePaginee(['artisans-a-verifier'], lireArtisansAVerifier);
  const metiers = useMetiers().data;
  return (
    <PageDeSection>
      <Liste requete={requete} vide={t.vide} siVide={<SuiteAdmin />} grille>
        {(artisan) => <Carte artisan={artisan} metiers={metiers} />}
      </Liste>
    </PageDeSection>
  );
}

const Carte = ({ artisan, metiers }: { artisan: ArtisanAVerifier; metiers?: Metiers }) => (
  <CarteResume
    titre={artisan.nomAffichage}
    lien={`/admin/artisans/${artisan.id}`}
    statut={artisan.statutVerification}
    lignes={[
      [t.metiers, nomsMetiers(metiers, artisan.specialites)],
      [t.annuaire, t.annuaires[artisan.resultatAnnuaire]],
      [t.ville, artisan.villeIntervention],
      [t.inscription, formaterDate(artisan.creeLe)],
    ]}
  />
);
