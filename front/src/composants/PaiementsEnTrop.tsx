import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lirePaiementsEnTrop, rembourserEnTrop } from '../api/admin';
import type { PaiementEnTrop } from '../api/schemas';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';
import { ActionConfirmee } from './Action';
import { Details } from './Details';

const t = textes.paiementsAdmin.enTrop;

/** Argent reçu en trop, les plus récents d'abord ; rien ne s'affiche s'il n'y en a pas. */
export function PaiementsEnTrop() {
  const requete = useQuery({
    queryKey: ['paiements-en-trop'],
    queryFn: () => lirePaiementsEnTrop(0),
  });
  const elements = requete.data?.elements ?? [];
  if (elements.length === 0) return null;
  return (
    <section aria-labelledby="paiements-en-trop">
      <h2 id="paiements-en-trop">{t.titre}</h2>
      <p className="discret">{t.aide}</p>
      {elements.map((enTrop) => (
        <Fiche key={enTrop.id} enTrop={enTrop} />
      ))}
    </section>
  );
}

function Fiche({ enTrop }: { enTrop: PaiementEnTrop }) {
  const { id, paiementId, statut } = enTrop;
  return (
    <article className="offre carte-resume">
      <h3>{t.numero(id)}</h3>
      <p>
        {t.motifs[enTrop.motif]} — {t.statuts[statut]}
      </p>
      <Details lignes={lignes(enTrop)} />
      <Link to={`/admin/paiements/${paiementId}`}>{`${t.paiement} n° ${paiementId}`}</Link>
      {statut === 'A_REMBOURSER' && <Relance id={id} />}
    </article>
  );
}

const Relance = ({ id }: { id: number }) => (
  <ActionConfirmee
    libelle={t.relancer}
    nomComplet={t.relancerNom(id)}
    titre={t.relancerTitre(id)}
    texte={t.relancerTexte}
    apparence="danger"
    action={() => rembourserEnTrop(id)}
    reussite={t.relance(id)}
  />
);

function lignes(enTrop: PaiementEnTrop): [string, string][] {
  const resultat: [string, string][] = [
    [textes.paiement.montant, `${formaterPrix(enTrop.montantCentimes)} (${enTrop.devise})`],
    [textes.admin.creeLe, formaterDate(enTrop.creeLe)],
    [t.tentatives, String(enTrop.tentatives)],
  ];
  if (enTrop.rembourseLe) resultat.push([t.statuts.REMBOURSE, formaterDate(enTrop.rembourseLe)]);
  return resultat;
}
