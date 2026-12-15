import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { annulerDemande, lireDemande, publierDemande } from '../api/demandes';
import type { Demande } from '../api/schemas';
import { Action, ActionConfirmee } from '../composants/Action';
import { Details } from '../composants/Details';
import { Donnees } from '../composants/Donnees';
import { nomMetier, useMetiers } from '../composants/metiers';
import { OffresRecues } from '../composants/OffresRecues';
import { Page } from '../composants/Page';
import { useIdentifiant } from '../composants/parametres';
import { PhotosDemande } from '../composants/PhotosDemande';
import { Statut } from '../composants/Statut';
import { formaterDate, formaterFourchette } from '../format';
import { textes } from '../textes';

const { demandes: t } = textes;

export function DemandeClient() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['demande', id], queryFn: () => lireDemande(id) });
  return (
    <Page titre={requete.data?.titre ?? t.detail}>
      <Donnees requete={requete}>{(demande) => <Contenu demande={demande} />}</Donnees>
    </Page>
  );
}

function Contenu({ demande }: { demande: Demande }) {
  return (
    <>
      <Suite demande={demande} />
      <div className="fiche">
        <div className="fiche-principale">
          <PhotosDemande demande={demande} />
          <Besoin description={demande.description} />
        </div>
        <Resume demande={demande} />
      </div>
      {demande.statut !== 'BROUILLON' && <OffresRecues demandeId={demande.id} />}
    </>
  );
}

/** Ce qu'il reste à faire, selon l'état de la demande. */
function Suite({ demande }: { demande: Demande }) {
  if (demande.masquee) return <p className="information">{t.masquee}</p>;
  if (demande.statut === 'ATTRIBUEE') {
    return (
      <p className="information">
        {t.attribuee} <Link to="/missions">{textes.navigation.mesMissions}</Link>
      </p>
    );
  }
  if (demande.statut !== 'BROUILLON') return null;
  return (
    <div className="information bandeau-action">
      <p>{t.brouillonAide}</p>
      <Action libelle={t.publier} action={() => publierDemande(demande.id)} reussite={t.publiee} />
    </div>
  );
}

export function Besoin({ description }: { description: string }) {
  return (
    <section>
      <h2>{t.besoin}</h2>
      <p className="texte-libre">{description}</p>
    </section>
  );
}

/** Résumé à côté des photos : statut, budget, informations pratiques, annulation. */
function Resume({ demande }: { demande: Demande }) {
  const metiers = useMetiers();
  const { budgetMinCentimes, budgetMaxCentimes } = demande;
  return (
    <aside className="fiche-resume" aria-label={t.detail}>
      <Statut valeur={demande.statut} />
      <p className="fiche-prix">{formaterFourchette(budgetMinCentimes, budgetMaxCentimes)}</p>
      <Details
        lignes={[
          [t.metier, nomMetier(metiers.data, demande.specialiteId)],
          [t.dateSouhaitee, formaterDate(demande.dateInterventionSouhaitee)],
          [t.urgence, textes.urgences[demande.urgence]],
          [t.lieu, `${demande.codePostal} ${demande.ville}`],
        ]}
      />
      <Annulation demande={demande} />
    </aside>
  );
}

function Annulation({ demande: { id, statut } }: { demande: Demande }) {
  if (statut !== 'BROUILLON' && statut !== 'PUBLIEE') return null;
  return (
    <div className="actions">
      <ActionConfirmee
        large
        libelle={t.annulerAction}
        titre={t.annulerTitre}
        texte={t.annulerConfirmation}
        apparence="danger"
        action={() => annulerDemande(id)}
        reussite={t.annulee}
      />
    </div>
  );
}
