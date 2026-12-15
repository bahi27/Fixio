import { annulerVersement, lireVersementsAdmin, relancerVersement } from '../api/admin';
import type { VersementAdmin } from '../api/schemas';
import { Action, ActionConfirmee } from '../composants/Action';
import { Details } from '../composants/Details';
import { FiltreChoix, Filtres, useListeFiltree } from '../composants/Filtres';
import { Liste } from '../composants/Liste';
import { PageDeSection } from '../composants/PageDeSection';
import { Statut } from '../composants/Statut';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';
import { SuiteAdmin } from '../composants/SuiteListeVide';

const { admin, paiementsAdmin, versements, versementsAdmin: t, statuts } = textes;
const CRITERES = ['statut'] as const;
const STATUTS = (
  ['EN_ATTENTE_COMPTE', 'EN_COURS', 'A_RELANCER', 'EFFECTUE', 'ANNULE'] as const
).map((s) => [s, statuts[s]] as const);

/** Versements aux artisans : les échecs se relancent, un versement fait peut s'annuler. */
export function AdminVersements() {
  const requete = useListeFiltree('versements-admin', CRITERES, lireVersementsAdmin);
  return (
    <PageDeSection>
      <Filtres>
        <FiltreChoix nom="statut" etiquette={admin.statut} options={STATUTS} />
      </Filtres>
      <Liste requete={requete} vide={t.vide} siVide={<SuiteAdmin />}>
        {(versement) => <Fiche versement={versement} />}
      </Liste>
    </PageDeSection>
  );
}

function Fiche({ versement }: { versement: VersementAdmin }) {
  const { id, statut } = versement;
  return (
    <article className="offre">
      <h2>{t.numero(id)}</h2>
      <Statut valeur={statut} />
      <Details lignes={[...montants(versement), ...suivi(versement)]} />
      {(statut === 'A_RELANCER' || statut === 'EN_ATTENTE_COMPTE') && <Relance id={id} />}
      {statut === 'EFFECTUE' && <Annulation id={id} />}
    </article>
  );
}

const montants = (v: VersementAdmin): [string, string][] => [
  [versements.brut, formaterPrix(v.montantBrutCentimes)],
  [versements.commission, formaterPrix(v.commissionCentimes)],
  [t.net, formaterPrix(v.montantNetCentimes)],
  [t.paiement, String(v.paiementId)],
  [paiementsAdmin.mission, String(v.missionId)],
  [paiementsAdmin.artisan, String(v.profilArtisanId)],
];

function suivi(v: VersementAdmin): [string, string][] {
  const resultat: [string, string][] = [
    [versements.creeLe, formaterDate(v.creeLe)],
    [t.tentatives, String(v.tentatives)],
  ];
  if (v.transfertExterne) resultat.push([paiementsAdmin.reference, v.transfertExterne]);
  if (v.derniereErreur) resultat.push([t.erreur, v.derniereErreur]);
  if (v.tenteLe) resultat.push([t.tenteLe, formaterDate(v.tenteLe)]);
  if (v.clotureLe) resultat.push([versements.clotureLe, formaterDate(v.clotureLe)]);
  return resultat;
}

const Relance = ({ id }: { id: number }) => (
  <Action
    libelle={t.relancer}
    nomComplet={t.relancerNom(id)}
    apparence="secondaire"
    action={() => relancerVersement(id)}
    reussite={t.relance(id)}
  />
);

const Annulation = ({ id }: { id: number }) => (
  <ActionConfirmee
    libelle={t.annuler}
    nomComplet={t.annulerNom(id)}
    titre={t.annulerTitre(id)}
    texte={t.annulerTexte}
    apparence="danger"
    action={() => annulerVersement(id)}
    reussite={t.annule(id)}
  />
);
