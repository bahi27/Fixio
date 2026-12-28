import type { ChangeEvent } from 'react';

interface Proprietes {
  libelle: string;
  accept: string;
  enCours: boolean;
  choisir: (fichier: File) => void;
  className: string;
}

/** L'envoi part dès le choix : un seul geste, comme sur les téléphones. */
export function ChoixFichier({ libelle, accept, enCours, choisir, className }: Proprietes) {
  const surChoix = ({ currentTarget }: ChangeEvent<HTMLInputElement>) => {
    const fichier = currentTarget.files?.[0];
    if (fichier) choisir(fichier);
    // Vidé pour pouvoir choisir de nouveau le même fichier après une erreur.
    currentTarget.value = '';
  };
  return (
    <label className={`choix-fichier ${className}`}>
      {libelle}
      <input
        type="file"
        className="visuellement-cache"
        accept={accept}
        disabled={enCours}
        onChange={surChoix}
      />
    </label>
  );
}
