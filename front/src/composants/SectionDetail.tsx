import type { ReactNode } from 'react';
import { textes } from '../textes';
import { Chronologie } from './Chronologie';
import type { Evenement } from './Chronologie';
import { Details } from './Details';
import { useSectionVisee } from './useSectionVisee';

interface Section {
  /** Aussi dans l'adresse (`#messages`) : une notification mène à la bonne section. */
  id: string;
  titre: string;
  /** Actions secondaires de la section, en bas : annuler, retirer, changer la date. */
  actions?: ReactNode;
  children: ReactNode;
}

/** Une partie d'une page de détail. Y aller par un lien y déplace la lecture. */
export function SectionDetail({ id, titre, actions, children }: Section) {
  return (
    <section className="detail-section" id={id} aria-labelledby={`titre-${id}`}>
      <h2 id={`titre-${id}`} ref={useSectionVisee(id)} tabIndex={-1}>
        {titre}
      </h2>
      {children}
      {actions && <div className="actions detail-actions">{actions}</div>}
    </section>
  );
}

interface Resume {
  /** Six au maximum : l'essentiel, le reste est dans les sections. */
  lignes: [string, ReactNode][];
  note?: string | false;
  actions?: ReactNode;
}

export const ResumeDetail = ({ lignes, note, actions }: Resume) => (
  <SectionDetail id="resume" titre={textes.detail.resume} actions={actions}>
    <Details lignes={lignes} />
    {note && <p className="discret">{note}</p>}
  </SectionDetail>
);

/** Repliés au départ : utiles parfois, jamais nécessaires pour avancer. */
export const HistoriqueDetail = ({ children }: { children: ReactNode }) => (
  <section aria-labelledby="titre-historique">
    <details className="detail-section detail-repliable">
      <summary>
        <h2 id="titre-historique">{textes.detail.historique}</h2>
      </summary>
      {children}
    </details>
  </section>
);

export const HistoriqueSimple = ({ evenements }: { evenements: Evenement[] }) => (
  <HistoriqueDetail>
    <Chronologie evenements={evenements} />
  </HistoriqueDetail>
);
