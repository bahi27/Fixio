import { lireComptes, reactiverCompte, suspendreCompte } from '../api/admin';
import type { Compte } from '../api/schemas';
import { Action } from '../composants/Action';
import { ActionMotif } from '../composants/ActionMotif';
import { Details } from '../composants/Details';
import { FiltreChoix, FiltreSaisie, Filtres, useListeFiltree } from '../composants/Filtres';
import { Liste } from '../composants/Liste';
import { PageDeSection } from '../composants/PageDeSection';
import { Statut } from '../composants/Statut';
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
        {(compte) => <FicheCompte compte={compte} />}
      </Liste>
    </PageDeSection>
  );
}

function FicheCompte({ compte }: { compte: Compte }) {
  return (
    <article className="offre">
      <h2>{compte.emailMasque}</h2>
      <Statut valeur={compte.statut} />
      <Details
        lignes={[
          [admin.role, admin.roles[compte.role]],
          [admin.creeLe, formaterDate(compte.creeLe)],
        ]}
      />
      <ActionsCompte compte={compte} />
    </article>
  );
}

/** Un compte administrateur ne se suspend pas : aucun bouton ne le propose. */
function ActionsCompte({ compte }: { compte: Compte }) {
  if (compte.statut === 'SUSPENDU') return <Reactivation compte={compte} />;
  if (compte.statut !== 'ACTIF' || compte.role === 'ADMIN') return null;
  return <Suspension compte={compte} />;
}

function Reactivation({ compte: { id, emailMasque } }: { compte: Compte }) {
  return (
    <Action
      libelle={t.reactiver}
      nomComplet={t.reactiverNom(emailMasque)}
      action={() => reactiverCompte(id)}
      reussite={t.reactive(emailMasque)}
    />
  );
}

function Suspension({ compte: { id, emailMasque } }: { compte: Compte }) {
  return (
    <ActionMotif
      libelle={t.suspendre}
      nomComplet={t.suspendreNom(emailMasque)}
      titre={t.suspendreTitre(emailMasque)}
      texte={t.suspendreTexte}
      etiquette={t.motif}
      obligatoire={false}
      apparence="danger"
      action={(motif) => suspendreCompte(id, motif)}
      reussite={t.suspendu(emailMasque)}
    />
  );
}
