import { lireComptes } from '../api/admin';
import type { Compte } from '../api/schemas';
import { CarteResume } from '../composants/CarteResume';
import { FiltreChoix, FiltreSaisie, Filtres, useListeFiltree } from '../composants/Filtres';
import { Liste } from '../composants/Liste';
import { PageDeSection } from '../composants/PageDeSection';
import { formaterDate } from '../format';
import { textes } from '../textes';
import { SuiteAdmin } from '../composants/SuiteListeVide';

const { admin, comptes: t, statuts } = textes;
const CRITERES = ['role', 'statut', 'email'] as const;
const ROLES = Object.entries(admin.roles);
const STATUTS = (['ACTIF', 'SUSPENDU', 'DESACTIVE'] as const).map((s) => [s, statuts[s]] as const);

export function AdminComptes() {
  const requete = useListeFiltree('comptes', CRITERES, lireComptes);
  return (
    <PageDeSection>
      <Filtres>
        <FiltreChoix nom="role" etiquette={admin.role} options={ROLES} />
        <FiltreChoix nom="statut" etiquette={admin.statut} options={STATUTS} />
        <FiltreSaisie nom="email" etiquette={t.email} aide={t.emailAide} type="email" />
      </Filtres>
      <Liste requete={requete} vide={t.vide} siVide={<SuiteAdmin />}>
        {(compte) => <Carte compte={compte} />}
      </Liste>
    </PageDeSection>
  );
}

const Carte = ({ compte }: { compte: Compte }) => (
  <CarteResume
    titre={compte.emailMasque}
    lien={`/admin/comptes/${compte.id}`}
    statut={compte.statut}
    lignes={[
      [admin.role, admin.roles[compte.role]],
      [admin.creeLe, formaterDate(compte.creeLe)],
    ]}
  />
);
