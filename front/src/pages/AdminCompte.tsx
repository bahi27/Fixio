import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireCompte, reactiverCompte, suspendreCompte } from '../api/admin';
import type { Metiers } from '../api/metiers';
import type { FicheCompte as Compte } from '../api/schemas';
import { Action } from '../composants/Action';
import { ActionMotif } from '../composants/ActionMotif';
import { BoiteEtape } from '../composants/BoiteEtape';
import { Donnees } from '../composants/Donnees';
import { HistoriqueAdmin, cheminJournal } from '../composants/HistoriqueAdmin';
import { nomsMetiers, useMetiers } from '../composants/metiers';
import { PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { COMPTE_ADMIN } from '../composants/prochaineEtape';
import { ResumeDetail } from '../composants/SectionDetail';
import { pageDecrite } from '../composants/sections';
import { formaterDate } from '../format';
import { textes } from '../textes';

const { admin, comptes: t } = textes;

export function AdminCompte() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['compte-admin', id], queryFn: () => lireCompte(id) });
  const compte = requete.data;
  return (
    <PageDetail
      retour={pageDecrite('/admin/comptes')}
      titre={compte?.email ?? t.detail}
      sousTitre={compte ? [t.type(admin.roles[compte.role]), formaterDate(compte.creeLe)] : []}
      statut={compte?.statut}
    >
      <Donnees requete={requete}>{(lu) => <Contenu compte={lu} />}</Donnees>
    </PageDetail>
  );
}

function Contenu({ compte }: { compte: Compte }) {
  const { id, role, creeLe } = compte;
  const metiers = useMetiers().data;
  return (
    <>
      <BoiteEtape etape={COMPTE_ADMIN[compte.statut]}>
        {() => <Reactivation compte={compte} />}
      </BoiteEtape>
      <ResumeDetail
        lignes={resume(compte, metiers)}
        actions={<ActionsSecondaires compte={compte} />}
      />
      <HistoriqueAdmin
        cible="UTILISATEUR"
        cibleId={id}
        creation={{ date: creeLe, quoi: t.cree, qui: admin.roles[role] }}
      />
    </>
  );
}

const resume = (compte: Compte, metiers?: Metiers): [string, string][] => [
  [t.numeroIntitule, String(compte.id)],
  [t.emailIntitule, compte.email],
  [t.nom, `${compte.prenom} ${compte.nom}`],
  [t.telephone, compte.telephone ?? t.sansTelephone],
  [admin.role, admin.roles[compte.role]],
  ...metiersArtisan(compte, metiers),
  [admin.creeLe, formaterDate(compte.creeLe)],
];

const metiersArtisan = (compte: Compte, metiers?: Metiers): [string, string][] =>
  compte.role === 'ARTISAN' ? [[admin.metiers, nomsMetiers(metiers, compte.specialites)]] : [];

/** Un compte administrateur ne se suspend pas : aucun bouton ne le propose. */
const ActionsSecondaires = ({ compte }: { compte: Compte }) => (
  <>
    <Link to={cheminJournal({ acteurId: String(compte.id) })} className="bouton bouton-secondaire">
      {t.voirActions}
    </Link>
    {compte.statut === 'ACTIF' && compte.role !== 'ADMIN' && <Suspension compte={compte} />}
  </>
);

const Reactivation = ({ compte: { id, email } }: { compte: Compte }) => (
  <Action
    libelle={t.reactiver}
    nomComplet={t.reactiverNom(email)}
    action={() => reactiverCompte(id)}
    reussite={t.reactive(email)}
  />
);

const Suspension = ({ compte: { id, email } }: { compte: Compte }) => (
  <ActionMotif
    libelle={t.suspendre}
    nomComplet={t.suspendreNom(email)}
    titre={t.suspendreTitre(email)}
    texte={t.suspendreTexte}
    etiquette={t.motif}
    obligatoire={false}
    apparence="danger"
    action={(motif) => suspendreCompte(id, motif)}
    reussite={t.suspendu(email)}
  />
);
