import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { z } from 'zod';
import {
  ajouterPhoto,
  annulerDemande,
  cheminPhotos,
  lireDemande,
  lirePhotos,
  publierDemande,
  supprimerPhoto,
} from '../api/demandes';
import type { Demande, Photo } from '../api/schemas';
import { Action, ActionConfirmee } from '../composants/Action';
import { Champ } from '../composants/Champ';
import { Details } from '../composants/Details';
import { Donnees } from '../composants/Donnees';
import { Formulaire } from '../composants/Formulaire';
import { nomMetier, useMetiers } from '../composants/metiers';
import { OffresRecues } from '../composants/OffresRecues';
import { Page } from '../composants/Page';
import { useIdentifiant } from '../composants/parametres';
import { Photos } from '../composants/Photos';
import { Statut } from '../composants/Statut';
import { useFormulaire } from '../composants/useFormulaire';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';

const { demandes: t } = textes;

const schemaPhoto = z.object({
  fichier: z
    .array(z.instanceof(File))
    .transform((fichiers) => fichiers[0])
    .refine((fichier) => fichier !== undefined && fichier.size > 0, {
      error: textes.erreurs.obligatoire,
    }),
});

export function DemandeClient() {
  const id = useIdentifiant();
  const requete = useQuery({ queryKey: ['demande', id], queryFn: () => lireDemande(id) });
  return (
    <Page titre={requete.data?.titre ?? t.detail}>
      <Donnees requete={requete}>
        {(demande) => (
          <>
            <Statut valeur={demande.statut} />
            <Suite demande={demande} />
            <Informations demande={demande} />
            <PhotosDemande demande={demande} />
            {demande.statut !== 'BROUILLON' && <OffresRecues demandeId={id} />}
            <Annulation demande={demande} />
          </>
        )}
      </Donnees>
    </Page>
  );
}

/** Ce qu'il reste à faire, selon l'état de la demande. */
function Suite({ demande }: { demande: Demande }) {
  if (demande.statut === 'ATTRIBUEE') {
    return (
      <p className="information">
        {t.attribuee} <Link to="/missions">{textes.navigation.mesMissions}</Link>
      </p>
    );
  }
  if (demande.statut !== 'BROUILLON') return null;
  return (
    <div className="information">
      <p>{t.brouillonAide}</p>
      <Action libelle={t.publier} action={() => publierDemande(demande.id)} reussite={t.publiee} />
    </div>
  );
}

function Informations({ demande }: { demande: Demande }) {
  const metiers = useMetiers();
  const { budgetMinCentimes, budgetMaxCentimes } = demande;
  return (
    <section>
      <h2>{t.besoin}</h2>
      <p className="texte-libre">{demande.description}</p>
      <Details
        lignes={[
          [t.metier, nomMetier(metiers.data, demande.specialiteId)],
          [t.budget, t.entre(formaterPrix(budgetMinCentimes), formaterPrix(budgetMaxCentimes))],
          [t.dateSouhaitee, formaterDate(demande.dateInterventionSouhaitee)],
          [t.urgence, textes.urgences[demande.urgence]],
          [t.lieu, `${demande.codePostal} ${demande.ville}`],
        ]}
      />
    </section>
  );
}

function PhotosDemande({ demande: { id, statut } }: { demande: Demande }) {
  const requete = useQuery({ queryKey: ['photos', id], queryFn: () => lirePhotos(id) });
  const modifiable = statut === 'BROUILLON';
  const suppression = (photo: Photo, rang: number) => (
    <SuppressionPhoto demandeId={id} photoId={photo.id} rang={rang} />
  );
  const actions = modifiable ? suppression : undefined;
  return (
    <section>
      <h2>{t.photos}</h2>
      <Donnees requete={requete}>
        {(photos) => <Photos photos={photos} chemin={cheminPhotos(id)} actions={actions} />}
      </Donnees>
      {modifiable && <AjoutPhoto demandeId={id} />}
    </section>
  );
}

interface Suppression {
  demandeId: number;
  photoId: number;
  rang: number;
}

function SuppressionPhoto({ demandeId, photoId, rang }: Suppression) {
  return (
    <Action
      libelle={textes.photos.supprimerCourt}
      nomComplet={textes.photos.supprimer(rang)}
      apparence="danger"
      action={() => supprimerPhoto(demandeId, photoId)}
      reussite={textes.photos.supprimee}
    />
  );
}

function AjoutPhoto({ demandeId }: { demandeId: number }) {
  const etat = useFormulaire(schemaPhoto, async ({ fichier }) => {
    if (fichier) await ajouterPhoto(demandeId, fichier);
  });
  return (
    <Formulaire etat={etat} envoi={textes.photos.ajouter}>
      <Champ
        nom="fichier"
        type="file"
        etiquette={textes.photos.choisir}
        aide={textes.nouvelleDemande.photosAide}
        accept="image/jpeg,image/png,image/webp"
      />
    </Formulaire>
  );
}

function Annulation({ demande: { id, statut } }: { demande: Demande }) {
  if (statut !== 'BROUILLON' && statut !== 'PUBLIEE') return null;
  return (
    <section>
      <ActionConfirmee
        libelle={t.annulerAction}
        titre={t.annulerTitre}
        texte={t.annulerConfirmation}
        apparence="danger"
        action={() => annulerDemande(id)}
        reussite={t.annulee}
      />
    </section>
  );
}
