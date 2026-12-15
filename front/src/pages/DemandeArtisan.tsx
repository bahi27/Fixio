import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { z } from 'zod';
import { cheminPhotosArtisan, lireDemandeDisponible, proposerOffre } from '../api/artisan';
import type { DemandeArtisan as Demande, DemandeArtisanDetail as Detail } from '../api/schemas';
import { useAnnoncer } from '../composants/annonce';
import { Champ, ChampLong } from '../composants/Champ';
import { Details } from '../composants/Details';
import { Donnees } from '../composants/Donnees';
import { Formulaire } from '../composants/Formulaire';
import { nomMetier, useMetiers } from '../composants/metiers';
import { Page } from '../composants/Page';
import { useIdentifiant } from '../composants/parametres';
import { Besoin } from './DemandeClient';
import { Photos } from '../composants/Photos';
import { useFormulaire } from '../composants/useFormulaire';
import { formaterDate, jourDans } from '../format';
import { euros, heures, texteFacultatif, validiteOffre } from '../regles';
import { textes } from '../textes';

const { artisan: t, demandes } = textes;
const PRIX_MAX_CENTIMES = 10_000_000;

const schema = z.object({
  prixProposeCentimes: euros.refine((prix) => prix <= PRIX_MAX_CENTIMES, {
    error: textes.erreurs.prixMax,
  }),
  dureeEstimeeHeures: heures,
  dateExpiration: validiteOffre,
  description: texteFacultatif(2000),
});

export function DemandeArtisan() {
  const id = useIdentifiant();
  const requete = useQuery({
    queryKey: ['demande-disponible', id],
    queryFn: () => lireDemandeDisponible(id),
  });
  return (
    <Page titre={requete.data?.demande.titre ?? demandes.detail}>
      <Donnees requete={requete}>{(detail) => <Contenu detail={detail} />}</Donnees>
    </Page>
  );
}

function Contenu({ detail: { demande, piecesJointes } }: { detail: Detail }) {
  return (
    <div className="fiche">
      <div className="fiche-principale">
        <section>
          <h2 className="visuellement-cache">{demandes.photos}</h2>
          <Photos photos={piecesJointes} chemin={cheminPhotosArtisan(demande.id)} />
        </section>
        <Besoin description={demande.description} />
      </div>
      <aside className="fiche-resume" aria-label={demandes.detail}>
        <Informations demande={demande} />
        {demande.statut === 'PUBLIEE' && <Proposition demandeId={demande.id} />}
      </aside>
    </div>
  );
}

/** L'artisan ne voit ni le budget ni l'adresse : le métier, la date, l'urgence, la ville. */
function Informations({ demande }: { demande: Demande }) {
  const metiers = useMetiers();
  return (
    <>
      <p className="fiche-prix">{nomMetier(metiers.data, demande.specialiteId)}</p>
      <Details
        lignes={[
          [demandes.dateSouhaitee, formaterDate(demande.dateInterventionSouhaitee)],
          [demandes.urgence, textes.urgences[demande.urgence]],
          [demandes.lieu, `${demande.codePostal} ${demande.ville}`],
        ]}
      />
    </>
  );
}

function Proposition({ demandeId }: { demandeId: number }) {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const etat = useFormulaire(schema, async (offre) => {
    await proposerOffre(demandeId, offre);
    annoncer(t.offreEnvoyee, { chemin: '/artisan/offres' });
    await naviguer('/artisan/offres');
  });
  return (
    <section className="fiche-formulaire">
      <h2>{t.offreTitre}</h2>
      <Formulaire etat={etat} envoi={t.envoyerOffre}>
        <ChampsOffre />
      </Formulaire>
    </section>
  );
}

function ChampsOffre() {
  return (
    <>
      <Champ nom="prixProposeCentimes" etiquette={t.prix} aide={t.prixAide} inputMode="decimal" />
      <Champ nom="dureeEstimeeHeures" etiquette={t.duree} aide={t.dureeAide} inputMode="decimal" />
      <Validite />
      <ChampLong
        nom="description"
        etiquette={t.message}
        aide={t.messageAide}
        maxLength={2000}
        facultatif
      />
    </>
  );
}

function Validite() {
  return (
    <Champ
      nom="dateExpiration"
      type="date"
      etiquette={t.expiration}
      aide={t.expirationAide}
      min={jourDans(0)}
      max={jourDans(29)}
      defaultValue={jourDans(14)}
    />
  );
}
