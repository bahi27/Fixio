import { useMutation, useQueryClient } from '@tanstack/react-query';
import { envoyerPhotoProfil, retirerPhotoProfil } from '../api/compte';
import { ErreurApi, messageDe } from '../api/erreurs';
import { CLE_SESSION } from '../api/requetes';
import { TAILLE_PHOTO_MAX } from '../regles';
import { textes } from '../textes';
import { useAnnoncer } from './annonce';
import { ChoixFichier } from './ChoixFichier';

const { monCompte: t } = textes;

/** Changer ou retirer sa photo. Sans photo, l'avatar montre les initiales. */
export function PhotoProfil({ presente }: { presente: boolean }) {
  const { envoi, retrait } = useActionsPhoto();
  const enCours = envoi.isPending || retrait.isPending;
  const erreur = envoi.error ?? retrait.error;
  return (
    <div className="photo-profil">
      <ChoixFichier
        libelle={presente ? t.changerPhoto : t.ajouterPhoto}
        accept="image/jpeg,image/png,image/webp"
        enCours={enCours}
        choisir={envoi.mutate}
        className="lien-bouton"
      />
      {presente && <Retrait enCours={enCours} retirer={() => retrait.mutate()} />}
      {erreur && <p role="alert">{messageDe(erreur)}</p>}
    </div>
  );
}

const Retrait = ({ enCours, retirer }: { enCours: boolean; retirer: () => void }) => (
  <button
    type="button"
    className="lien-bouton"
    aria-disabled={enCours}
    onClick={() => !enCours && retirer()}
  >
    {t.retirerPhoto}
  </button>
);

/** La session porte la photo du menu : on la relit après chaque changement. */
function useActionsPhoto() {
  const requetes = useQueryClient();
  const annoncer = useAnnoncer();
  const onSuccess = async () => {
    await requetes.invalidateQueries({ queryKey: CLE_SESSION });
    annoncer(t.photoEnregistree);
  };
  const envoi = useMutation({
    mutationFn: async (fichier: File) => {
      if (fichier.size > TAILLE_PHOTO_MAX) {
        throw new ErreurApi(413, textes.erreurs.photoTropGrosse);
      }
      return envoyerPhotoProfil(fichier);
    },
    onSuccess,
  });
  return { envoi, retrait: useMutation({ mutationFn: retirerPhotoProfil, onSuccess }) };
}
