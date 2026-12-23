import { lirePaiementsAdmin } from '../api/admin';
import type { PaiementAdmin } from '../api/schemas';
import { CarteResume } from '../composants/CarteResume';
import { FiltreChoix, Filtres, useListeFiltree } from '../composants/Filtres';
import { Liste } from '../composants/Liste';
import { PageDeSection } from '../composants/PageDeSection';
import { PaiementsEnTrop } from '../composants/PaiementsEnTrop';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';
import { SuiteAdmin } from '../composants/SuiteListeVide';

const { admin, paiementsAdmin: t, statuts } = textes;
const CRITERES = ['statut', 'litige'] as const;
const STATUTS = (['EN_ATTENTE', 'PAYE', 'LIBERE', 'REMBOURSE'] as const).map(
  (s) => [s, statuts[s]] as const,
);
const LITIGES = [
  ['true', t.avecLitige],
  ['false', t.sansLitige],
] as const;

/** Paiements et contestations ; la décision se prend sur la page du paiement. */
export function AdminPaiements() {
  const requete = useListeFiltree('paiements-admin', CRITERES, lirePaiementsAdmin);
  return (
    <PageDeSection>
      <PaiementsEnTrop />
      <Filtres>
        <FiltreChoix nom="statut" etiquette={admin.statut} options={STATUTS} />
        <FiltreChoix nom="litige" etiquette={t.litige} options={LITIGES} />
      </Filtres>
      <Liste requete={requete} vide={t.vide} siVide={<SuiteAdmin />}>
        {(paiement) => <Fiche paiement={paiement} />}
      </Liste>
    </PageDeSection>
  );
}

const Fiche = ({ paiement }: { paiement: PaiementAdmin }) => (
  <CarteResume
    titre={t.numero(paiement.id)}
    lien={`/admin/paiements/${paiement.id}`}
    statut={paiement.statut}
    lignes={[
      [textes.paiement.montant, formaterPrix(paiement.montantCentimes)],
      [t.mission, `n° ${paiement.missionId}`],
      [admin.creeLe, formaterDate(paiement.creeLe)],
    ]}
  >
    {paiement.litigeLe && <p>{textes.paiement.litige}</p>}
  </CarteResume>
);
