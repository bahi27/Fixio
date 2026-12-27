import { demasquerDemande, lireDemandesAdmin, masquerDemande } from '../api/admin';
import type { DemandeAdmin } from '../api/schemas';
import { Action } from '../composants/Action';
import { ActionMotif } from '../composants/ActionMotif';
import { Pastille } from '../composants/Annonce';
import { Details } from '../composants/Details';
import { FiltreChoix, Filtres, useListeFiltree } from '../composants/Filtres';
import { Liste } from '../composants/Liste';
import { PageDeSection } from '../composants/PageDeSection';
import { Statut } from '../composants/Statut';
import { formaterDate, formaterBudget } from '../format';
import { textes } from '../textes';
import { SuiteAdmin } from '../composants/SuiteListeVide';

const { admin, moderation: t, statuts } = textes;
const CRITERES = ['statut', 'masquee'] as const;
const STATUTS = (['BROUILLON', 'PUBLIEE', 'ATTRIBUEE', 'TERMINEE', 'ANNULEE'] as const).map(
  (s) => [s, statuts[s]] as const,
);
const VISIBILITES = [
  ['true', t.masquees],
  ['false', t.visibles],
] as const;

export function AdminDemandes() {
  const requete = useListeFiltree('demandes-admin', CRITERES, lireDemandesAdmin);
  return (
    <PageDeSection>
      <Filtres>
        <FiltreChoix nom="statut" etiquette={admin.statut} options={STATUTS} />
        <FiltreChoix nom="masquee" etiquette={t.visibilite} options={VISIBILITES} />
      </Filtres>
      <Liste requete={requete} vide={t.vide} siVide={<SuiteAdmin />}>
        {(demande) => <FicheDemande demande={demande} />}
      </Liste>
    </PageDeSection>
  );
}

function FicheDemande({ demande }: { demande: DemandeAdmin }) {
  return (
    <article className="offre">
      <h2>{demande.titre}</h2>
      <div className="actions">
        <Statut valeur={demande.statut} />
        {demande.masquee && <Pastille ton="attente">{t.masquee}</Pastille>}
      </div>
      <Details lignes={lignes(demande)} />
      <p className="offre-message texte-libre">{demande.description}</p>
      <Moderation demande={demande} />
    </article>
  );
}

const lignes = (demande: DemandeAdmin): [string, string][] => [
  ...(demande.precisionMetier ? [[t.precision, demande.precisionMetier] as [string, string]] : []),
  [t.ville, `${demande.codePostal} ${demande.ville}`],
  [
    t.budget,
    formaterBudget(
      demande.budgetMinCentimes,
      demande.budgetMaxCentimes,
      textes.demandes.sansBudget,
    ),
  ],
  [admin.creeLe, formaterDate(demande.creeLe)],
  [t.clientEtiquette, t.client(demande.clientId)],
];

function Moderation({ demande }: { demande: DemandeAdmin }) {
  if (demande.masquee) return <Demasquage demande={demande} />;
  return demande.statut === 'PUBLIEE' ? <Masquage demande={demande} /> : null;
}

function Demasquage({ demande: { id, titre } }: { demande: DemandeAdmin }) {
  return (
    <Action
      libelle={t.demasquer}
      nomComplet={t.demasquerNom(titre)}
      apparence="secondaire"
      action={() => demasquerDemande(id)}
      reussite={t.demasque(titre)}
    />
  );
}

function Masquage({ demande: { id, titre } }: { demande: DemandeAdmin }) {
  return (
    <ActionMotif
      libelle={t.masquer}
      nomComplet={t.masquerNom(titre)}
      titre={t.masquerTitre(titre)}
      texte={t.masquerTexte}
      etiquette={t.motif}
      obligatoire={false}
      apparence="danger"
      action={(motif) => masquerDemande(id, motif)}
      reussite={t.masque(titre)}
    />
  );
}
