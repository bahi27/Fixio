import { useRef, useState } from 'react';
import type { ChangeEvent } from 'react';
import { textes } from '../textes';
import { Champ } from './Champ';

const { nouvelleDemande: t } = textes;

/**
 * Le navigateur remplace la sélection d'un champ fichier à chaque choix : on garde ici les photos déjà
 * choisies et on les remet dans le champ, que le formulaire lit au moment de l'envoi.
 */
export function ChampPhotos() {
  const { choisies, ajouter, retirer } = usePhotos();
  return (
    <>
      <Champ
        nom="photos"
        type="file"
        etiquette={t.photos}
        aide={t.photosAide}
        accept="image/jpeg,image/png,image/webp"
        multiple
        facultatif
        onChange={ajouter}
      />
      <PhotosChoisies photos={choisies} retirer={retirer} />
    </>
  );
}

function usePhotos() {
  const [choisies, setChoisies] = useState<File[]>([]);
  const champ = useRef<HTMLInputElement | null>(null);
  const remplacer = (photos: File[]) => {
    setChoisies(photos);
    if (champ.current) champ.current.files = enListe(photos);
  };
  return {
    choisies,
    ajouter: (evenement: ChangeEvent<HTMLInputElement>) => {
      champ.current = evenement.currentTarget;
      remplacer([...choisies, ...Array.from(evenement.currentTarget.files ?? [])]);
    },
    retirer: (rang: number) => remplacer(choisies.filter((_, autre) => autre !== rang)),
  };
}

function enListe(photos: File[]): FileList {
  const transfert = new DataTransfer();
  for (const photo of photos) transfert.items.add(photo);
  return transfert.files;
}

interface Choisies {
  photos: File[];
  retirer: (rang: number) => void;
}

function PhotosChoisies({ photos, retirer }: Choisies) {
  if (photos.length === 0) return null;
  return (
    <div className="photos-choisies">
      <p aria-live="polite">{t.photosChoisies(photos.length)}</p>
      <ul>
        {photos.map((photo, rang) => (
          <li key={`${photo.name}-${rang}`}>
            <span>{photo.name}</span>
            <Retrait nom={photo.name} retirer={() => retirer(rang)} />
          </li>
        ))}
      </ul>
    </div>
  );
}

const Retrait = ({ nom, retirer }: { nom: string; retirer: () => void }) => (
  <button
    type="button"
    className="bouton bouton-discret"
    aria-label={t.retirerPhoto(nom)}
    onClick={retirer}
  >
    {t.retirer}
  </button>
);
