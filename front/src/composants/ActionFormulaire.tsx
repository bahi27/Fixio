import { useRef } from 'react';
import type { ReactNode } from 'react';
import { textes } from '../textes';
import { Bouton } from './Bouton';
import type { Apparence } from './Bouton';

interface Proprietes {
  libelle: string;
  titre: string;
  apparence?: Apparence;
  /** Le formulaire ; il ferme la fenêtre une fois enregistré. */
  children: (fermer: () => void) => ReactNode;
}

/** Bouton qui ouvre un formulaire dans une fenêtre : la page garde une seule action principale. */
export function ActionFormulaire({ libelle, titre, apparence, children }: Proprietes) {
  const fenetre = useRef<HTMLDialogElement>(null);
  const fermer = () => fenetre.current?.close();
  return (
    <div>
      <Bouton apparence={apparence} onClick={() => fenetre.current?.showModal()}>
        {libelle}
      </Bouton>
      <dialog ref={fenetre} aria-label={titre}>
        <h2>{titre}</h2>
        <Contenu fermer={fermer}>{children}</Contenu>
        <Bouton apparence="discret" large onClick={fermer}>
          {textes.commun.annuler}
        </Bouton>
      </dialog>
    </div>
  );
}

/** Composant à part : la fermeture ne lit la fenêtre qu'au moment d'agir, jamais au rendu. */
const Contenu = ({ fermer, children }: Pick<Proprietes, 'children'> & { fermer: () => void }) =>
  children(fermer);
