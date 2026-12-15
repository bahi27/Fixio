import { useContext, useEffect, useRef, useState } from 'react';
import type {
  InputHTMLAttributes,
  ReactNode,
  SelectHTMLAttributes,
  TextareaHTMLAttributes,
} from 'react';
import { textes } from '../textes';
import { Icone } from './Icone';
import { Etiquette } from './Etiquette';
import { ContexteErreurs } from './useFormulaire';

interface Base {
  nom: string;
  etiquette: string;
  aide?: string;
  facultatif?: boolean;
}

type Saisie = Base & InputHTMLAttributes<HTMLInputElement>;
type SaisieLongue = Base & TextareaHTMLAttributes<HTMLTextAreaElement>;
type Liste = Base & SelectHTMLAttributes<HTMLSelectElement>;

export function Champ({ nom, etiquette, aide, facultatif, ...autres }: Saisie) {
  const attributs = useAttributs({ nom, aide, facultatif });
  return (
    <Enveloppe {...{ nom, etiquette, aide, facultatif }}>
      <input {...attributs} {...autres} />
    </Enveloppe>
  );
}

/**
 * Mot de passe masqué par défaut. Le bouton « œil » l'affiche ou le masque ; son nom reste le
 * même et `aria-pressed` dit son état. Le champ redevient masqué à l'envoi du formulaire.
 */
export function ChampMotDePasse({ nom, etiquette, aide, facultatif, ...autres }: Saisie) {
  const attributs = useAttributs({ nom, aide, facultatif });
  const [visible, setVisible] = useState(false);
  const champ = useMasquerALEnvoi(setVisible);
  return (
    <Enveloppe {...{ nom, etiquette, aide, facultatif }}>
      <div className="saisie-mot-de-passe">
        <input ref={champ} {...attributs} {...autres} type={visible ? 'text' : 'password'} />
        <BoutonOeil nom={nom} visible={visible} basculer={() => setVisible(!visible)} />
      </div>
    </Enveloppe>
  );
}

interface Oeil {
  nom: string;
  visible: boolean;
  basculer: () => void;
}

function BoutonOeil({ nom, visible, basculer }: Oeil) {
  return (
    <button
      type="button"
      className="bouton-oeil"
      aria-label={textes.commun.afficherMotDePasse}
      aria-pressed={visible}
      aria-controls={nom}
      onClick={basculer}
    >
      <Icone nom={visible ? 'oeilBarre' : 'oeil'} />
    </button>
  );
}

function useMasquerALEnvoi(setVisible: (visible: boolean) => void) {
  const champ = useRef<HTMLInputElement>(null);
  useEffect(() => {
    const formulaire = champ.current?.form;
    const masquer = () => setVisible(false);
    formulaire?.addEventListener('submit', masquer);
    return () => formulaire?.removeEventListener('submit', masquer);
  }, [setVisible]);
  return champ;
}

export function ChampLong({ nom, etiquette, aide, facultatif, ...autres }: SaisieLongue) {
  const attributs = useAttributs({ nom, aide, facultatif });
  return (
    <Enveloppe {...{ nom, etiquette, aide, facultatif }}>
      <textarea rows={5} {...attributs} {...autres} />
    </Enveloppe>
  );
}

export function ChampListe({ nom, etiquette, aide, facultatif, ...autres }: Liste) {
  const attributs = useAttributs({ nom, aide, facultatif });
  return (
    <Enveloppe {...{ nom, etiquette, aide, facultatif }}>
      <select {...attributs} {...autres} />
    </Enveloppe>
  );
}

/** Relie le champ à son aide et à son erreur pour les lecteurs d'écran. */
function useAttributs({ nom, aide, facultatif }: Omit<Base, 'etiquette'>) {
  const erreur = useContext(ContexteErreurs)[nom];
  const descriptions = [aide && `${nom}-aide`, erreur && `${nom}-erreur`].filter(Boolean);
  return {
    id: nom,
    name: nom,
    required: !facultatif,
    'aria-required': !facultatif,
    'aria-invalid': erreur ? true : undefined,
    'aria-describedby': descriptions.join(' ') || undefined,
  };
}

function Enveloppe({ children, ...base }: Base & { children: ReactNode }) {
  const { nom, etiquette, facultatif } = base;
  const erreur = useContext(ContexteErreurs)[nom];
  return (
    <div className={erreur ? 'champ champ-en-erreur' : 'champ'}>
      <Etiquette pour={nom} texte={etiquette} facultatif={facultatif} />
      {children}
      <Precisions nom={nom} aide={base.aide} erreur={erreur} />
    </div>
  );
}

function Precisions({ nom, aide, erreur }: { nom: string; aide?: string; erreur?: string }) {
  return (
    <>
      {erreur && (
        <p id={`${nom}-erreur`} className="erreur-champ avec-erreur">
          <Icone nom="alerte" />
          {erreur}
        </p>
      )}
      {aide && (
        <p id={`${nom}-aide`} className="discret">
          {aide}
        </p>
      )}
    </>
  );
}
