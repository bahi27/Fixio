import type { ReactNode } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { libererPaiement, lirePaiementAdmin, rembourserPaiement } from '../api/admin';
import type { PaiementAdmin } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { Details } from '../composants/Details';
import { Donnees } from '../composants/Donnees';
import { cheminJournal } from '../composants/HistoriqueAdmin';
import { LienPrincipal } from '../composants/LienPrincipal';
import { CorpsDetail, PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { pageDecrite } from '../composants/sections';
import { sectionJournal, sectionResume } from '../composants/sectionsCommunes';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';

const { admin, paiementsAdmin: t, paiement: argent, detail: titres, suite } = textes;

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
      titre={paiement ? t.titreDetail(paiement.id, paiement.missionId) : t.detail}
      parents={[pageDecrite('/admin/paiements')]}
      statut={paiement?.statut}
    >
      <Donnees requete={requete}>{(lu) => <Contenu paiement={lu} />}</Donnees>
    </PageDetail>
  );
}

interface Proprietes {
  paiement: PaiementAdmin;
}

/** Un paiement libéré reste remboursable tant que l'artisan n'est pas versé : le serveur vérifie. */
function Contenu({ paiement }: Proprietes) {
  const { id, statut, litigeLe, montantCentimes, payeLe, creeLe, missionId } = paiement;
  const remboursable = statut === 'PAYE' || statut === 'LIBERE';
  const conteste = litigeLe && statut === 'PAYE';
  return (
    <CorpsDetail
      reperes={[
        [argent.montant, formaterPrix(montantCentimes)],
        payeLe ? [t.payeLe, formaterDate(payeLe)] : [admin.creeLe, formaterDate(creeLe)],
        [t.mission, `n° ${missionId}`],
      ]}
      etape={conteste ? suite.paiement.litige : suite.paiement[statut]}
      action={<ActionPrincipale paiement={paiement} />}
      sections={sections(paiement)}
      zoneSensible={remboursable && <Remboursement id={id} />}
    />
  );
}

const sections = (paiement: PaiementAdmin) => [
  sectionResume(<Details lignes={lignes(paiement)} />),
  sectionJournal({
    cible: 'PAIEMENT',
    cibleId: paiement.id,
    creation: { date: paiement.creeLe, quoi: t.cree, qui: admin.roles.CLIENT },
  }),
];

function lignes(p: PaiementAdmin): [string, ReactNode][] {
  const resultat: [string, ReactNode][] = [
    [t.client, <Link to={`/admin/comptes/${p.clientId}`}>{titres.compte(p.clientId)}</Link>],
    [t.artisan, <Link to={`/admin/artisans/${p.profilArtisanId}`}>n° {p.profilArtisanId}</Link>],
  ];
  if (p.paiementExterne) resultat.push([t.reference, p.paiementExterne]);
  if (p.litigeLe) resultat.push([t.litigeLe, formaterDate(p.litigeLe)]);
  if (p.clotureLe) resultat.push([t.clotureLe, formaterDate(p.clotureLe)]);
  return resultat;
}

function ActionPrincipale({ paiement: { id, statut } }: Proprietes) {
  if (statut !== 'PAYE') {
    const journal = cheminJournal({ cible: 'PAIEMENT', cibleId: String(id) });
    return <LienPrincipal vers={journal} texte={titres.voirJournal} />;
  }
  return (
    <ActionConfirmee
      libelle={t.liberer}
      nomComplet={t.libererNom(id)}
      titre={t.libererTitre(id)}
      texte={t.libererTexte}
      action={() => libererPaiement(id)}
      reussite={t.libere(id)}
    />
  );
}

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
