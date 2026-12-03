import type { ReactNode } from 'react';
import type { Photo } from '../api/schemas';
import { textes } from '../textes';

interface Proprietes {
  photos: Photo[];
  /** Adresse des pièces jointes ; le serveur vérifie la session à chaque image. */
  chemin: string;
  actions?: (photo: Photo, rang: number) => ReactNode;
}

export function Photos({ photos, chemin, actions }: Proprietes) {
  if (photos.length === 0) return <p className="discret">{textes.demandes.aucunePhoto}</p>;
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
