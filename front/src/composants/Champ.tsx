import { useContext } from 'react';
import type {
  InputHTMLAttributes,
  ReactNode,
  SelectHTMLAttributes,
  TextareaHTMLAttributes,
} from 'react';
import { textes } from '../textes';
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
    'aria-invalid': erreur ? true : undefined,
    'aria-describedby': descriptions.join(' ') || undefined,
  };
}

function Enveloppe({ children, ...base }: Base & { children: ReactNode }) {
  const { nom, etiquette, facultatif } = base;
  const erreur = useContext(ContexteErreurs)[nom];
  return (
    <div className={erreur ? 'champ champ-en-erreur' : 'champ'}>
      <label htmlFor={nom}>
        {etiquette}
        {facultatif && <span className="discret"> {textes.commun.facultatif}</span>}
      </label>
      <Precisions nom={nom} aide={base.aide} erreur={erreur} />
      {children}
    </div>
  );
}

function Precisions({ nom, aide, erreur }: { nom: string; aide?: string; erreur?: string }) {
  return (
    <>
      {aide && (
        <p id={`${nom}-aide`} className="discret">
          {aide}
        </p>
      )}
      {erreur && (
        <p id={`${nom}-erreur`} className="erreur-champ">
          {erreur}
        </p>
      )}
    </>
  );
}
