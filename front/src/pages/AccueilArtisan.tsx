import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireAccueilArtisan } from '../api/accueil';
import type { DemandeArtisan, RendezVous } from '../api/schemas';
import { useSession } from '../auth/session';
import { CarteDemandeArtisan } from '../composants/CartesDemandes';
import { Donnees } from '../composants/Donnees';
import { Icone } from '../composants/Icone';
import { EtatVide } from '../composants/Liste';
import { Page } from '../composants/Page';
import { formaterHeure, formaterJour } from '../format';
import { textes } from '../textes';
import { ProfilAVerifier } from './DemandesDisponibles';
import { PastilleDate } from './AccueilLignes';

const t = textes.accueil.connecte;

/** Accueil de l'artisan : ses rendez-vous à venir, puis les nouvelles demandes de ses métiers. */
export function AccueilArtisan() {
  const prenom = useSession().data?.prenom ?? '';
  const requete = useQuery({ queryKey: ['accueil-artisan'], queryFn: lireAccueilArtisan });
  return (
    <Page titre={t.bonjour(prenom)} classe="accueil-connecte">
      <Donnees requete={requete}>
        {({ rendezVous, nouvellesDemandes, profilVerifie, aUnMetier }) => (
          <>
            <ProchainsRendezVous rendezVous={rendezVous} />
            {!aUnMetier && <SansMetier />}
            {aUnMetier && !profilVerifie && <ProfilAVerifier />}
            {aUnMetier && profilVerifie && <Nouvelles demandes={nouvellesDemandes} />}
          </>
        )}
      </Donnees>
    </Page>
  );
}

function SansMetier() {
  return (
    <div className="information avec-icone-bloc">
      <Icone nom="outil" />
      <div>
        <p>{t.artisan.sansMetier}</p>
        <Link to="/artisan/profil">{t.artisan.ajouterMetier}</Link>
      </div>
    </div>
  );
}

function ProchainsRendezVous({ rendezVous }: { rendezVous: RendezVous[] }) {
  return (
    <section aria-labelledby="titre-rendez-vous">
      <h2 id="titre-rendez-vous">{t.artisan.titre}</h2>
      {rendezVous.length === 0 ? (
        <EtatVide texte={t.artisan.aucunRendezVous} />
      ) : (
        <ul className="lignes">
          {rendezVous.map((un) => (
            <LigneRendezVous key={un.missionId} rendezVous={un} />
          ))}
        </ul>
      )}
    </section>
  );
}

/** Titre et ville seulement : l'adresse et le téléphone sont dans le détail de la mission. */
function LigneRendezVous({ rendezVous }: { rendezVous: RendezVous }) {
  const { datePlanifiee, titreDemande, ville, missionId } = rendezVous;
  const quand = datePlanifiee
    ? `${formaterJour(datePlanifiee)}, ${formaterHeure(datePlanifiee)}`
    : t.artisan.aFixer;
  return (
    <li>
      <Link to={`/artisan/missions/${missionId}`} className="ligne">
        {datePlanifiee ? <PastilleDate iso={datePlanifiee} /> : <span className="pastille-date" />}
        <span className="ligne-texte">
          <strong>{titreDemande}</strong>
          <span>{`${quand} · ${ville}`}</span>
        </span>
        <Icone nom="chevron" />
      </Link>
    </li>
  );
}

function Nouvelles({ demandes }: { demandes: DemandeArtisan[] }) {
  return (
    <section aria-labelledby="titre-nouvelles">
      <h2 id="titre-nouvelles">{t.artisan.nouvelles}</h2>
      {demandes.length === 0 ? (
        <EtatVide texte={t.artisan.aucuneDemande} />
      ) : (
        <ul className="grille">
          {demandes.map((demande) => (
            <li key={demande.id}>
              <CarteDemandeArtisan demande={demande} niveau={3} />
            </li>
          ))}
        </ul>
      )}
      <Link to="/artisan/demandes">{t.artisan.voirToutes}</Link>
    </section>
  );
}
