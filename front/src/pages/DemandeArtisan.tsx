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
    <>
      <Informations demande={demande} />
      <section>
        <h2>{demandes.photos}</h2>
        <Photos photos={piecesJointes} chemin={cheminPhotosArtisan(demande.id)} />
      </section>
      {demande.statut === 'PUBLIEE' && <Proposition demandeId={demande.id} />}
    </>
  );
}

function Informations({ demande }: { demande: Demande }) {
  const metiers = useMetiers();
  return (
    <section>
      <h2>{demandes.besoin}</h2>
      <p className="texte-libre">{demande.description}</p>
      <Details
        lignes={[
          [demandes.metier, nomMetier(metiers.data, demande.specialiteId)],
          [demandes.dateSouhaitee, formaterDate(demande.dateInterventionSouhaitee)],
          [demandes.urgence, textes.urgences[demande.urgence]],
          [demandes.lieu, `${demande.codePostal} ${demande.ville}`],
        ]}
      />
    </section>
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
    <section>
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
      <div className="cote-a-cote">
        <Champ nom="prixProposeCentimes" etiquette={t.prix} inputMode="decimal" />
        <Champ nom="dureeEstimeeHeures" etiquette={t.duree} inputMode="decimal" />
      </div>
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
      min={jourDans(0)}
      max={jourDans(29)}
      defaultValue={jourDans(14)}
    />
  );
}
