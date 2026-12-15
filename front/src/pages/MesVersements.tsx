import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Link, useSearchParams } from 'react-router-dom';
import type { CompteVersement, Versement } from '../api/schemas';
import {
  activerCompteVersement,
  actualiserCompteVersement,
  lireCompteVersement,
  lireVersements,
} from '../api/versements';
import { Action } from '../composants/Action';
import { Details } from '../composants/Details';
import { Donnees } from '../composants/Donnees';
import { Liste } from '../composants/Liste';
import { Page } from '../composants/Page';
import { usePage } from '../composants/parametres';
import { Statut } from '../composants/Statut';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';

const { versements: t } = textes;

/** Compte de versement de l'artisan et argent reçu ou attendu, commission comprise. */
export function MesVersements() {
  return (
    <Page titre={t.titre}>
      <Compte />
      <Historique />
    </Page>
  );
}

/** Au retour du prestataire (« ?retour=1 »), l'état est relu chez lui et non dans notre base. */
function Compte() {
  const [parametres] = useSearchParams();
  const retour = parametres.has('retour');
  const requete = useQuery({
    queryKey: ['compte-versement', retour],
    queryFn: retour ? actualiserCompteVersement : lireCompteVersement,
  });
  return (
    <section aria-labelledby="titre-compte">
      <h2 id="titre-compte">{t.compte}</h2>
      {parametres.has('rafraichir') && <p role="status">{t.lienExpire}</p>}
      <Donnees requete={requete}>{(compte) => <Etat compte={compte} />}</Donnees>
    </section>
  );
}

function Etat({ compte: { enLigne, etat } }: { compte: CompteVersement }) {
  if (!enLigne) return <p>{t.inactif}</p>;
  return (
    <>
      {etat && <Statut valeur={etat} />}
      <p>{etat ? t.etats[etat] : t.sansCompte}</p>
      {etat !== 'ACTIF' && (
        <>
          <p className="discret">{t.aide}</p>
          <Action libelle={etat ? t.continuer : t.activer} action={ouvrirInscription} />
        </>
      )}
    </>
  );
}

const ouvrirInscription = async () => {
  const { url } = await activerCompteVersement();
  window.location.assign(url);
};

function Historique() {
  const page = usePage();
  const requete = useQuery({
    queryKey: ['mes-versements', page],
    queryFn: () => lireVersements(page),
    placeholderData: keepPreviousData,
    /** Un versement par mission : le numéro de la mission sert de clé de liste. */
    select: (resultat) => ({
      ...resultat,
      elements: resultat.elements.map((versement) => ({ ...versement, id: versement.missionId })),
    }),
  });
  return (
    <section aria-labelledby="titre-historique">
      <h2 id="titre-historique">{t.historique}</h2>
      <Liste requete={requete} vide={t.vide}>
        {(versement) => <Fiche versement={versement} />}
      </Liste>
    </section>
  );
}

function Fiche({ versement }: { versement: Versement }) {
  const { missionId, statut } = versement;
  return (
    <article className="offre">
      <h3>
        <Link to={`/artisan/missions/${missionId}`}>{textes.paiement.mission(missionId)}</Link>
      </h3>
      <Statut valeur={statut} />
      <p>{textes.paiement.versementArtisan[statut]}</p>
      <Details lignes={lignes(versement)} />
    </article>
  );
}

function lignes(versement: Versement): [string, string][] {
  const resultat: [string, string][] = [
    [t.brut, formaterPrix(versement.montantBrutCentimes)],
    [t.commission, formaterPrix(versement.commissionCentimes)],
    [t.net, formaterPrix(versement.montantNetCentimes)],
    [t.creeLe, formaterDate(versement.creeLe)],
  ];
  if (versement.clotureLe) resultat.push([t.clotureLe, formaterDate(versement.clotureLe)]);
  return resultat;
}
