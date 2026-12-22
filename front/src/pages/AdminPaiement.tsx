import type { ReactNode } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { libererPaiement, lirePaiementAdmin, rembourserPaiement } from '../api/admin';
import type { PaiementAdmin } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import type { Apparence } from '../composants/Bouton';
import { BoiteEtape } from '../composants/BoiteEtape';
import { Donnees } from '../composants/Donnees';
import { HistoriqueAdmin } from '../composants/HistoriqueAdmin';
import { PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { etapePaiementAdmin } from '../composants/prochaineEtape';
import { ResumeDetail } from '../composants/SectionDetail';
import { pageDecrite } from '../composants/sections';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';

const { admin, paiementsAdmin: t, paiement: argent, detail: titres } = textes;

/** Un paiement : en cas de désaccord, l'administration verse ou rembourse. */
export function AdminPaiement() {
  const id = useIdentifiant();
  const requete = useQuery({
    queryKey: ['paiement-admin', id],
    queryFn: () => lirePaiementAdmin(id),
  });
  const paiement = requete.data;
  return (
    <PageDetail
      retour={pageDecrite('/admin/paiements')}
      titre={paiement ? t.numero(paiement.id) : t.detail}
      sousTitre={
        paiement ? [argent.mission(paiement.missionId), formaterDate(paiement.creeLe)] : []
      }
      statut={paiement?.statut}
    >
      <Donnees requete={requete}>{(lu) => <Contenu paiement={lu} />}</Donnees>
    </PageDetail>
  );
}

interface Proprietes {
  paiement: PaiementAdmin;
}

function Contenu({ paiement }: Proprietes) {
  const { id, creeLe } = paiement;
  const etape = etapePaiementAdmin(paiement);
  return (
    <>
      <BoiteEtape etape={etape}>{() => <Liberation id={id} />}</BoiteEtape>
      <ResumeDetail
        lignes={lignes(paiement)}
        actions={<Decisions paiement={paiement} sansVerser={Boolean(etape.bouton)} />}
      />
      <HistoriqueAdmin
        cible="PAIEMENT"
        cibleId={id}
        creation={{ date: creeLe, quoi: t.cree, qui: admin.roles.CLIENT }}
      />
    </>
  );
}

/** Un paiement libéré reste remboursable tant que l'artisan n'est pas versé : le serveur vérifie. */
const Decisions = ({
  paiement: { id, statut },
  sansVerser,
}: Proprietes & { sansVerser: boolean }) => (
  <>
    {statut === 'PAYE' && !sansVerser && <Liberation id={id} apparence="secondaire" />}
    {(statut === 'PAYE' || statut === 'LIBERE') && <Remboursement id={id} />}
  </>
);

function lignes(p: PaiementAdmin): [string, ReactNode][] {
  const resultat: [string, ReactNode][] = [
    [argent.montant, formaterPrix(p.montantCentimes)],
    [t.client, <Link to={`/admin/comptes/${p.clientId}`}>{titres.compte(p.clientId)}</Link>],
    [t.artisan, <Link to={`/admin/artisans/${p.profilArtisanId}`}>n° {p.profilArtisanId}</Link>],
  ];
  if (p.paiementExterne) resultat.push([t.reference, p.paiementExterne]);
  if (p.payeLe) resultat.push([t.payeLe, formaterDate(p.payeLe)]);
  if (p.clotureLe) resultat.push([t.clotureLe, formaterDate(p.clotureLe)]);
  else if (p.litigeLe) resultat.push([t.litigeLe, formaterDate(p.litigeLe)]);
  return resultat;
}

const Liberation = ({ id, apparence }: { id: number; apparence?: Apparence }) => (
  <ActionConfirmee
    libelle={t.liberer}
    nomComplet={t.libererNom(id)}
    titre={t.libererTitre(id)}
    texte={t.libererTexte}
    apparence={apparence}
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
