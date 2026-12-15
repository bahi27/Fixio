import { useId, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { textes } from '../textes';
import { useAction } from './Action';
import { Bouton } from './Bouton';
import type { Apparence } from './Bouton';
import { Icone } from './Icone';
import { Etiquette, MentionObligatoire } from './Etiquette';

const { commun, erreurs } = textes;
export const MOTIF_MIN = 5;
export const MOTIF_MAX = 500;

interface Proprietes {
  libelle: string;
  nomComplet: string;
  titre: string;
  texte: string;
  etiquette: string;
  /** Un motif obligatoire fait de 5 à 500 caractères ; sinon il peut rester vide. */
  obligatoire: boolean;
  apparence?: Apparence;
  action: (motif: string | null) => Promise<unknown>;
  reussite: string;
}

/** Bouton qui ouvre une fenêtre de confirmation avec un motif à saisir. */
export function ActionMotif(proprietes: Proprietes) {
  const fenetre = useRef<HTMLDialogElement>(null);
  return (
    <div>
      <Bouton
        apparence={proprietes.apparence}
        aria-label={proprietes.nomComplet}
        onClick={() => fenetre.current?.showModal()}
      >
        {proprietes.libelle}
      </Bouton>
      <dialog ref={fenetre} aria-label={proprietes.titre}>
        <SaisieMotif {...proprietes} fermer={() => fenetre.current?.close()} />
      </dialog>
    </div>
  );
}

/** Message d'erreur du motif saisi, ou null s'il convient. */
export function erreurMotif(motif: string, obligatoire: boolean): string | null {
  const longueur = motif.trim().length;
  if (longueur > MOTIF_MAX) return erreurs.tropLong(MOTIF_MAX);
  if (obligatoire && longueur < MOTIF_MIN) return erreurs.motifCourt(MOTIF_MIN);
  return null;
}

function SaisieMotif(proprietes: Proprietes & { fermer: () => void }) {
  const { titre, texte, libelle, apparence, fermer } = proprietes;
  const saisie = useSaisieMotif(proprietes);
  return (
    <form noValidate onSubmit={saisie.soumettre}>
      <h2>{titre}</h2>
      <p>{texte}</p>
      {proprietes.obligatoire && <MentionObligatoire />}
      <ChampMotif {...proprietes} {...saisie} />
      <div className="actions">
        <Bouton type="submit" apparence={apparence} enCours={saisie.enCours}>
          {saisie.enCours ? commun.enCours : libelle}
        </Bouton>
        <Bouton apparence="secondaire" onClick={fermer}>
          {commun.annuler}
        </Bouton>
      </div>
    </form>
  );
}

/** Le motif n'est envoyé que s'il convient ; la fenêtre se ferme après la réponse du serveur. */
function useSaisieMotif({
  obligatoire,
  action,
  reussite,
  fermer,
}: Proprietes & { fermer: () => void }) {
  const [valeur, changer] = useState('');
  const [erreur, setErreur] = useState<string | null>(null);
  const envoi = useAction(() => action(valeur.trim() || null), reussite, fermer);
  const soumettre = (evenement: FormEvent) => {
    evenement.preventDefault();
    const trouvee = erreurMotif(valeur, obligatoire);
    setErreur(trouvee);
    if (!trouvee) envoi.lancer();
  };
  return { valeur, changer, erreur, enCours: envoi.enCours, soumettre };
}

interface Champ {
  etiquette: string;
  obligatoire: boolean;
  valeur: string;
  changer: (valeur: string) => void;
  erreur: string | null;
}

function ChampMotif({ etiquette, obligatoire, valeur, changer, erreur }: Champ) {
  const id = useId();
  const idErreur = `${id}-erreur`;
  return (
    <div className={erreur ? 'champ champ-en-erreur' : 'champ'}>
      <Etiquette pour={id} texte={etiquette} facultatif={!obligatoire} />
      <textarea
        {...{ id, name: 'motif', rows: 4, maxLength: MOTIF_MAX, value: valeur }}
        required={obligatoire}
        aria-required={obligatoire}
        {...(erreur ? { 'aria-invalid': true, 'aria-describedby': idErreur } : {})}
        onChange={(evenement) => changer(evenement.target.value)}
      />
      {erreur && <ErreurMotif id={idErreur} texte={erreur} />}
    </div>
  );
}

function ErreurMotif({ id, texte }: { id: string; texte: string }) {
  return (
    <p id={id} className="erreur-champ avec-erreur">
      <Icone nom="alerte" />
      {texte}
    </p>
  );
}
