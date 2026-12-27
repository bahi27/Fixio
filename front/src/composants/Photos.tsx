import type { ReactNode } from 'react';
import type { Photo } from '../api/schemas';
import { textes } from '../textes';
import { EtatVide } from './Liste';

interface Proprietes {
  photos: Photo[];
  /** Adresse des pièces jointes ; le serveur vérifie la session à chaque image. */
  chemin: string;
  actions?: (photo: Photo, rang: number) => ReactNode;
  /** Sans photo, ne rien afficher plutôt qu'un message : un rappel n'a pas à signaler l'absence. */
  discretSiVide?: boolean;
}

export function Photos({ photos, chemin, actions, discretSiVide = false }: Proprietes) {
  if (photos.length === 0) {
    return discretSiVide ? null : <EtatVide texte={textes.demandes.aucunePhoto} />;
  }
  return (
    <ul className="photos">
      {photos.map((photo, rang) => (
        <li key={photo.id}>
          <img
            src={`${chemin}/${photo.id}/contenu`}
            alt={textes.photos.alternative(rang + 1)}
            loading="lazy"
          />
          {actions?.(photo, rang + 1)}
        </li>
      ))}
    </ul>
  );
}
