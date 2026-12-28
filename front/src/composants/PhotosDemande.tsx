import { useQuery } from '@tanstack/react-query';
import { z } from 'zod';
import { ajouterPhoto, cheminPhotos, lirePhotos, supprimerPhoto } from '../api/demandes';
import type { Demande, Photo } from '../api/schemas';
import { photos } from '../regles';
import { textes } from '../textes';
import { Action } from './Action';
import { Champ } from './Champ';
import { Donnees } from './Donnees';
import { Formulaire } from './Formulaire';
import { Photos } from './Photos';
import { useFormulaire } from './useFormulaire';

const schemaPhoto = z.object({
  fichier: photos.refine((choisies) => choisies.length > 0, { error: textes.erreurs.obligatoire }),
});

/** Photos de la demande ; elles ne changent que tant qu'elle est un brouillon. */
interface Proprietes {
  demande: Demande;
  /** Rappel de la demande : rien plutôt qu'un message quand il n'y a pas de photo. */
  discretSiVide?: boolean;
}

export function PhotosDemande({ demande: { id, statut }, discretSiVide }: Proprietes) {
  const requete = useQuery({ queryKey: ['photos', id], queryFn: () => lirePhotos(id) });
  const modifiable = statut === 'BROUILLON';
  const actions = modifiable
    ? (photo: Photo, rang: number) => (
        <SuppressionPhoto demandeId={id} photoId={photo.id} rang={rang} />
      )
    : undefined;
  return (
    <>
      <Donnees requete={requete}>
        {(liste) => (
          <Photos {...{ photos: liste, chemin: cheminPhotos(id), actions, discretSiVide }} />
        )}
      </Donnees>
      {modifiable && <AjoutPhoto demandeId={id} />}
    </>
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
  const etat = useFormulaire(schemaPhoto, async ({ fichier: [photo] }) => {
    if (photo) await ajouterPhoto(demandeId, photo);
  });
  return (
    <Formulaire apparence="secondaire" etat={etat} envoi={textes.photos.ajouter}>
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
