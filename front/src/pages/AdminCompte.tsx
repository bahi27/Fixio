import { useQuery } from '@tanstack/react-query';
import { lireCompte, reactiverCompte, suspendreCompte } from '../api/admin';
import type { Compte } from '../api/schemas';
import { Action } from '../composants/Action';
import { ActionMotif } from '../composants/ActionMotif';
import { Details } from '../composants/Details';
import { Donnees } from '../composants/Donnees';
import { cheminJournal } from '../composants/HistoriqueAdmin';
import { LienPrincipal } from '../composants/LienPrincipal';
import { CorpsDetail, PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { pageDecrite } from '../composants/sections';
import { sectionJournal, sectionResume } from '../composants/sectionsCommunes';
import { formaterDate } from '../format';
import { textes } from '../textes';

const { admin, comptes: t, suite } = textes;

export function AdminCompte() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['compte-admin', id], queryFn: () => lireCompte(id) });
  const compte = requete.data;
  return (
    <PageDetail
      titre={compte ? t.titreDetail(compte.emailMasque) : t.detail}
      parents={[pageDecrite('/admin/comptes')]}
      statut={compte?.statut}
    >
      <Donnees requete={requete}>{(lu) => <Contenu compte={lu} />}</Donnees>
    </PageDetail>
  );
}

/** Un compte administrateur ne se suspend pas : aucun bouton ne le propose. */
function Contenu({ compte }: { compte: Compte }) {
  const suspensible = compte.statut === 'ACTIF' && compte.role !== 'ADMIN';
  return (
    <CorpsDetail
      reperes={[
        [admin.role, admin.roles[compte.role]],
        [admin.creeLe, formaterDate(compte.creeLe)],
      ]}
      etape={suite.compte[compte.statut]}
      action={<ActionPrincipale compte={compte} />}
      sections={sections(compte)}
      zoneSensible={suspensible && <Suspension compte={compte} />}
    />
  );
}

const sections = ({ id, emailMasque, role, creeLe }: Compte) => [
  sectionResume(
    <Details
      lignes={[
        [t.numeroIntitule, String(id)],
        [t.emailMasque, emailMasque],
        [admin.role, admin.roles[role]],
      ]}
    />,
  ),
  sectionJournal({
    cible: 'UTILISATEUR',
    cibleId: id,
    creation: { date: creeLe, quoi: t.cree, qui: admin.roles[role] },
  }),
];

function ActionPrincipale({ compte: { id, emailMasque, statut } }: { compte: Compte }) {
  if (statut !== 'SUSPENDU') {
    return <LienPrincipal vers={cheminJournal({ acteurId: String(id) })} texte={t.voirActions} />;
  }
  return (
    <Action
      libelle={t.reactiver}
      nomComplet={t.reactiverNom(emailMasque)}
      action={() => reactiverCompte(id)}
      reussite={t.reactive(emailMasque)}
    />
  );
}

const Suspension = ({ compte: { id, emailMasque } }: { compte: Compte }) => (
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
