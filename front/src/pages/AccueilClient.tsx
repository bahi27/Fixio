import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireAccueilClient } from '../api/accueil';
import type { DemandeAccueil, RendezVous } from '../api/schemas';
import { useSession } from '../auth/session';
import { Avatar } from '../composants/Avatar';
import { Donnees } from '../composants/Donnees';
import { EtatVide } from '../composants/Liste';
import { Page } from '../composants/Page';
import { formaterPrixCourt } from '../format';
import { textes } from '../textes';
import { CarteRendezVous, LigneDemandeAccueil } from './AccueilLignes';

const t = textes.accueil.connecte;

/** Accueil du client : qui lui a répondu, son prochain rendez-vous, puis toutes ses demandes. */
export function AccueilClient() {
  const prenom = useSession().data?.prenom ?? '';
  const requete = useQuery({ queryKey: ['accueil-client'], queryFn: lireAccueilClient });
  return (
    <Page titre={t.bonjour(prenom)} classe="accueil-connecte" action={<Deposer />}>
      <Donnees requete={requete}>{(donnees) => <Contenu {...donnees} />}</Donnees>
    </Page>
  );
}

const Deposer = () => (
  <Link to="/demandes/nouvelle" className="bouton bouton-secondaire">
    {textes.accueil.deposer}
  </Link>
);

interface Donnees {
  demandes: DemandeAccueil[];
  prochainRendezVous: RendezVous | null;
}

function Contenu({ demandes, prochainRendezVous }: Donnees) {
  const repondue = demandes.find((demande) => demande.offresEnAttente > 0);
  return (
    <>
      {(repondue || prochainRendezVous) && (
        <div className="accueil-blocs">
          {repondue && <Reponses demande={repondue} />}
          {prochainRendezVous && <CarteRendezVous rendezVous={prochainRendezVous} />}
        </div>
      )}
      <ToutesLesDemandes demandes={demandes} />
    </>
  );
}

/** Le bloc mis en avant : la demande la plus récente qui a des offres à comparer. */
function Reponses({ demande }: { demande: DemandeAccueil }) {
  const prix = demande.prixMinCentimes;
  return (
    <section className="carte-reponses" aria-labelledby="titre-reponses">
      <div className="visages" aria-hidden="true">
        {demande.artisansEnAttente.slice(0, 3).map(({ nomAffichage, photo }, rang) => (
          <Avatar key={`${nomAffichage}-${rang}`} nom={nomAffichage} photo={photo} />
        ))}
      </div>
      <h2 id="titre-reponses">{t.reponses(demande.offresEnAttente)}</h2>
      <p>{prix === null ? demande.titre : t.aPartirDe(demande.titre, formaterPrixCourt(prix))}</p>
      <Link to={`/demandes/${demande.id}`} className="bouton bouton-principal">
        {t.comparer}
      </Link>
    </section>
  );
}

function ToutesLesDemandes({ demandes }: { demandes: DemandeAccueil[] }) {
  return (
    <section aria-labelledby="titre-toutes">
      <h2 id="titre-toutes">{t.toutesDemandes}</h2>
      {demandes.length === 0 ? (
        <EtatVide texte={t.aucuneDemande} />
      ) : (
        <ul className="lignes">
          {demandes.map((demande) => (
            <LigneDemandeAccueil key={demande.id} demande={demande} />
          ))}
        </ul>
      )}
      <Link to="/demandes">{t.voirToutes}</Link>
    </section>
  );
}
