import { lireOffresAdmin } from '../api/admin';
import type { OffreAdmin } from '../api/schemas';
import { Details } from '../composants/Details';
import { FiltreChoix, FiltreSaisie, Filtres, useListeFiltree } from '../composants/Filtres';
import { Liste } from '../composants/Liste';
import { PageDeSection } from '../composants/PageDeSection';
import { Statut } from '../composants/Statut';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';
import { SuiteAdmin } from '../composants/SuiteListeVide';

const { admin, offresAdmin: t, statuts } = textes;
const CRITERES = ['statut', 'demandeId', 'artisanId'] as const;
const STATUTS = (['EN_ATTENTE', 'ACCEPTEE', 'REFUSEE', 'RETIREE', 'EXPIREE'] as const).map(
  (s) => [s, statuts[s]] as const,
);

export function AdminOffres() {
  const requete = useListeFiltree('offres-admin', CRITERES, lireOffresAdmin);
  return (
    <PageDeSection>
      <Filtres>
        <FiltreChoix nom="statut" etiquette={admin.statut} options={STATUTS} />
        <FiltreSaisie nom="demandeId" etiquette={t.demande} type="number" />
        <FiltreSaisie nom="artisanId" etiquette={t.artisan} type="number" />
      </Filtres>
      <Liste requete={requete} vide={t.vide} siVide={<SuiteAdmin />}>
        {(offre) => <FicheOffre offre={offre} />}
      </Liste>
    </PageDeSection>
  );
}

function FicheOffre({ offre }: { offre: OffreAdmin }) {
  return (
    <article className="offre">
      <h2>{t.numero(offre.id)}</h2>
      <Statut valeur={offre.statut} />
      <Details
        lignes={[
          [t.prix, formaterPrix(offre.prixProposeCentimes)],
          [t.demande, String(offre.demandeId)],
          [t.artisan, String(offre.artisanId)],
          [t.expiration, formaterDate(offre.dateExpiration)],
          [admin.creeLe, formaterDate(offre.creeLe)],
        ]}
      />
      {offre.description && <p className="offre-message texte-libre">{offre.description}</p>}
    </article>
  );
}
