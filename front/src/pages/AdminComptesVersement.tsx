import { lireComptesVersement } from '../api/admin';
import type { CompteVersementAdmin } from '../api/schemas';
import { Details } from '../composants/Details';
import { FiltreChoix, Filtres, useListeFiltree } from '../composants/Filtres';
import { Liste } from '../composants/Liste';
import { PageDeSection } from '../composants/PageDeSection';
import { Statut } from '../composants/Statut';
import { formaterDate } from '../format';
import { textes } from '../textes';
import { SuiteAdmin } from '../composants/SuiteListeVide';

const { admin, paiementsAdmin, versementsAdmin: t, statuts } = textes;
const CRITERES = ['etat'] as const;
const ETATS = (['EN_ATTENTE', 'ACTIF', 'RESTREINT'] as const).map((e) => [e, statuts[e]] as const);

/** Comptes des artisans chez le prestataire : identifiant et état, rien de personnel. */
export function AdminComptesVersement() {
  const requete = useListeFiltree('comptes-versement', CRITERES, lireComptesVersement);
  return (
    <PageDeSection>
      <Filtres>
        <FiltreChoix nom="etat" etiquette={t.etat} options={ETATS} />
      </Filtres>
      <Liste requete={requete} vide={t.comptesVide} siVide={<SuiteAdmin />}>
        {(compte) => <Fiche compte={compte} />}
      </Liste>
    </PageDeSection>
  );
}

const Fiche = ({ compte }: { compte: CompteVersementAdmin }) => (
  <article className="offre">
    <h2>{t.compte(compte.id)}</h2>
    <Statut valeur={compte.etat} />
    <Details
      lignes={[
        [paiementsAdmin.artisan, String(compte.profilArtisanId)],
        [paiementsAdmin.reference, compte.compteExterne],
        [admin.creeLe, formaterDate(compte.creeLe)],
        [t.etatLe, formaterDate(compte.etatLe)],
      ]}
    />
  </article>
);
