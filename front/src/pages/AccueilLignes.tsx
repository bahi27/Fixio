import { Link } from 'react-router-dom';
import type { DemandeAccueil, RendezVous } from '../api/schemas';
import { etatDemande, lienDemande, sousTitreDemande } from '../composants/etatDemande';
import { Icone } from '../composants/Icone';
import { iconeMetier, useMetiers } from '../composants/metiers';
import { PastilleTon } from '../composants/Statut';
import { formaterHeure, morceauxDate } from '../format';
import { textes } from '../textes';

const t = textes.accueil.connecte;

/** Une ligne de « Toutes vos demandes » : métier, titre, avec qui ou depuis quand, état. */
export function LigneDemandeAccueil({ demande }: { demande: DemandeAccueil }) {
  const { data: metiers } = useMetiers();
  const etat = etatDemande(demande);
  return (
    <li>
      <Link to={lienDemande(demande)} className="ligne">
        <span className="pastille-icone">
          <Icone nom={iconeMetier(metiers, demande.specialiteId)} />
        </span>
        <span className="ligne-texte">
          <strong>{demande.titre}</strong>
          <span>{sousTitreDemande(demande)}</span>
        </span>
        <PastilleTon ton={etat.ton} texte={etat.texte} />
        <Icone nom="chevron" />
      </Link>
    </li>
  );
}

/** Pastille calendrier : « VEN. 8 janvier ». */
export function PastilleDate({ iso }: { iso: string }) {
  const { jourSemaine, jour, mois } = morceauxDate(iso);
  return (
    <span className="pastille-date" aria-hidden="true">
      <span>{jourSemaine}</span>
      <strong>{jour}</strong>
      <span>{mois}</span>
    </span>
  );
}

/** Le prochain rendez-vous du client, daté : le serveur n'envoie que ceux qui ont une date. */
export function CarteRendezVous({ rendezVous }: { rendezVous: RendezVous }) {
  const { datePlanifiee, artisanNomAffichage, titreDemande, missionId } = rendezVous;
  const nom = artisanNomAffichage ?? '';
  return (
    <section className="carte-rendez-vous" aria-labelledby="titre-rendez-vous">
      <h2 id="titre-rendez-vous">{t.prochainRendezVous}</h2>
      {datePlanifiee && <Quand iso={datePlanifiee} nom={nom} titre={titreDemande} />}
      <p className="liens-carte">
        <Link to={`/missions/${missionId}#messages`}>{t.ecrire(nom)}</Link>
        <Link to={`/missions/${missionId}`}>{t.voirDetail}</Link>
      </p>
    </section>
  );
}

const Quand = ({ iso, nom, titre }: { iso: string; nom: string; titre: string }) => (
  <div className="quand">
    <PastilleDate iso={iso} />
    <div>
      <strong>{t.heureAvec(formaterHeure(iso), nom)}</strong>
      <p>{titre}</p>
    </div>
  </div>
);
