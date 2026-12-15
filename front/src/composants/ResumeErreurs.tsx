import { useEffect, useRef } from 'react';
import { textes } from '../textes';
import { Icone } from './Icone';
import type { Erreurs } from './useFormulaire';

interface Proprietes {
  erreurs: Erreurs;
  generale: string | null;
}

/** Résumé placé en haut du formulaire. Il prend le focus pour être lu dès l'échec. */
export function ResumeErreurs({ erreurs, generale }: Proprietes) {
  const bloc = useRef<HTMLDivElement>(null);
  const champs = Object.entries(erreurs);
  useEffect(() => bloc.current?.focus(), [erreurs, generale]);
  if (champs.length === 0 && !generale) return null;
  return (
    <div ref={bloc} role="alert" tabIndex={-1} className="alerte">
      <p className="avec-erreur">
        <Icone nom="alerte" />
        {generale ?? textes.erreurs.resume}
      </p>
      <ul>
        {champs.map(([nom, message]) => (
          <LienErreur key={nom} nom={nom} message={message} />
        ))}
      </ul>
    </div>
  );
}

function LienErreur({ nom, message }: { nom: string; message: string }) {
  const etiquette = document.querySelector(`label[for="${nom}"]`)?.firstChild?.textContent;
  return (
    <li>
      <a
        href={`#${nom}`}
        onClick={(evenement) => {
          evenement.preventDefault();
          document.getElementById(nom)?.focus();
        }}
      >
        {etiquette ? `${etiquette} : ${message}` : message}
      </a>
    </li>
  );
}
