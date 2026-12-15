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

const { demandes: t } = textes;

const schemaPhoto = z.object({
  fichier: photos.refine((choisies) => choisies.length > 0, { error: textes.erreurs.obligatoire }),
});

/** Photos de la demande ; elles ne changent que tant qu'elle est un brouillon. */
export function PhotosDemande({ demande: { id, statut } }: { demande: Demande }) {
  const requete = useQuery({ queryKey: ['photos', id], queryFn: () => lirePhotos(id) });
  const modifiable = statut === 'BROUILLON';
  const suppression = (photo: Photo, rang: number) => (
    <SuppressionPhoto demandeId={id} photoId={photo.id} rang={rang} />
  );
  const actions = modifiable ? suppression : undefined;
  return (
    <section>
      <h2 className="visuellement-cache">{t.photos}</h2>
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
