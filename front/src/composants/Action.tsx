import { useRef } from 'react';
import { useMutation } from '@tanstack/react-query';
import { messageDe } from '../api/erreurs';
import { textes } from '../textes';
import { useAnnoncer } from './annonce';
import { Bouton } from './Bouton';
import type { Apparence } from './Bouton';

interface Proprietes {
  libelle: string;
  /** Nom complet pour les lecteurs d'écran, quand plusieurs boutons ont le même libellé. */
  nomComplet?: string;
  apparence?: Apparence;
  /** Toute la largeur disponible. */
  large?: boolean;
  action: () => Promise<unknown>;
  /** Message affiché en haut de la page après la réussite, si l'action ne change pas de page. */
  reussite?: string;
}

/** Bouton qui agit tout de suite. */
export function Action({ libelle, nomComplet, apparence, large, action, reussite }: Proprietes) {
  const { enCours, lancer } = useAction(action, reussite);
  return (
    <div>
      <Bouton {...{ apparence, large, enCours }} aria-label={nomComplet} onClick={lancer}>
        {libelle}
      </Bouton>
    </div>
  );
}

/** Bouton qui demande confirmation dans une fenêtre, avec ce que l'action entraîne. */
export function ActionConfirmee(proprietes: Proprietes & { titre: string; texte: string }) {
  const { libelle, nomComplet, apparence, large } = proprietes;
  const { ouvrir, fenetre } = useFenetreConfirmation(proprietes);
  return (
    <div>
      <Bouton apparence={apparence} large={large} aria-label={nomComplet} onClick={ouvrir}>
        {libelle}
      </Bouton>
      {fenetre}
    </div>
  );
}

/** La fenêtre seule, pour qu'une entrée de menu puisse l'ouvrir : elle reste hors du menu caché. */
export function useFenetreConfirmation(
  proprietes: Proprietes & { titre: string; texte: string },
  apresFermeture?: () => void,
) {
  const element = useRef<HTMLDialogElement>(null);
  const fenetre = (
    <dialog ref={element} aria-label={proprietes.titre} onClose={apresFermeture}>
      <Confirmation {...proprietes} fermer={() => element.current?.close()} />
    </dialog>
  );
  return { ouvrir: () => element.current?.showModal(), fenetre };
}

interface Contenu extends Proprietes {
  titre: string;
  texte: string;
  fermer: () => void;
}

function Confirmation({ titre, texte, libelle, apparence, action, reussite, fermer }: Contenu) {
  const { enCours, lancer } = useAction(action, reussite, fermer);
  return (
    <>
      <h2>{titre}</h2>
      <p>{texte}</p>
      <div className="actions">
        <Bouton apparence={apparence} enCours={enCours} onClick={lancer}>
          {enCours ? textes.commun.enCours : libelle}
        </Bouton>
        <Bouton apparence="secondaire" onClick={fermer}>
          {textes.commun.annuler}
        </Bouton>
      </div>
    </>
  );
}

/**
 * Le résultat s'affiche en haut de la page, même en cas d'échec : après un conflit, la page est relue
 * et le bouton a pu disparaître.
 */
export function useAction(action: () => Promise<unknown>, reussite?: string, apres?: () => void) {
  const annoncer = useAnnoncer();
  const mutation = useMutation({
    mutationFn: action,
    onSuccess: () => {
      apres?.();
      if (reussite) annoncer(reussite);
    },
    onError: (erreur) => {
      apres?.();
      annoncer(messageDe(erreur), { ton: 'alerte' });
    },
  });
  return { enCours: mutation.isPending, lancer: () => mutation.mutate() };
}
