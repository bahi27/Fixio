import { libererPaiement, lirePaiementsAdmin, rembourserPaiement } from '../api/admin';
import type { PaiementAdmin } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { Details } from '../composants/Details';
import { FiltreChoix, Filtres, useListeFiltree } from '../composants/Filtres';
import { Liste } from '../composants/Liste';
import { PageDeSection } from '../composants/PageDeSection';
import { Statut } from '../composants/Statut';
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

/** Paiements et litiges : l'administration verse ou rembourse un paiement reçu. */
export function AdminPaiements() {
  const requete = useListeFiltree('paiements-admin', CRITERES, lirePaiementsAdmin);
  return (
    <PageDeSection>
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

function Fiche({ paiement }: { paiement: PaiementAdmin }) {
  return (
    <article className="offre">
      <h2>{t.numero(paiement.id)}</h2>
      <Statut valeur={paiement.statut} />
      {paiement.litigeLe && <p>{textes.paiement.litige}</p>}
      <Details lignes={lignes(paiement)} />
      <Decisions paiement={paiement} />
    </article>
  );
}

function lignes(p: PaiementAdmin): [string, string][] {
  const resultat: [string, string][] = [
    [textes.paiement.montant, formaterPrix(p.montantCentimes)],
    [t.mission, String(p.missionId)],
    [t.client, String(p.clientId)],
    [t.artisan, String(p.profilArtisanId)],
    [admin.creeLe, formaterDate(p.creeLe)],
  ];
  if (p.paiementExterne) resultat.push([t.reference, p.paiementExterne]);
  if (p.payeLe) resultat.push([t.payeLe, formaterDate(p.payeLe)]);
  if (p.litigeLe) resultat.push([t.litigeLe, formaterDate(p.litigeLe)]);
  if (p.clotureLe) resultat.push([t.clotureLe, formaterDate(p.clotureLe)]);
  return resultat;
}

/** Un paiement libéré reste remboursable tant que l'artisan n'est pas versé : le serveur vérifie. */
function Decisions({ paiement: { id, statut } }: { paiement: PaiementAdmin }) {
  if (statut !== 'PAYE' && statut !== 'LIBERE') return null;
  return (
    <div className="actions">
      {statut === 'PAYE' && <Liberation id={id} />}
      <Remboursement id={id} />
    </div>
  );
}

const Liberation = ({ id }: { id: number }) => (
  <ActionConfirmee
    libelle={t.liberer}
    nomComplet={t.libererNom(id)}
    titre={t.libererTitre(id)}
    texte={t.libererTexte}
    action={() => libererPaiement(id)}
    reussite={t.libere(id)}
  />
);

const Remboursement = ({ id }: { id: number }) => (
  <ActionConfirmee
    libelle={t.rembourser}
    nomComplet={t.rembourserNom(id)}
    titre={t.rembourserTitre(id)}
    texte={t.rembourserTexte}
    apparence="danger"
    action={() => rembourserPaiement(id)}
    reussite={t.rembourse(id)}
  />
);
