import type { ReactNode } from 'react';
import { textes } from '../textes';
import { Chronologie } from './Chronologie';
import type { Evenement } from './Chronologie';
import { HistoriqueAdmin } from './HistoriqueAdmin';
import type { SectionDetail } from './SectionsDetail';

const { resume, historique } = textes.detail;

/** Première section de toute page de détail. */
export const sectionResume = (contenu: ReactNode): SectionDetail => ({
  id: 'resume',
  titre: resume,
  contenu,
});

/** Changements d'état connus de la personne. */
export const sectionHistorique = (evenements: Evenement[]): SectionDetail => ({
  id: 'historique',
  titre: historique,
  contenu: <Chronologie evenements={evenements} />,
});

/** Changements d'état lus dans le journal, pour l'administration. */
export const sectionJournal = (element: Parameters<typeof HistoriqueAdmin>[0]): SectionDetail => ({
  id: 'historique',
  titre: historique,
  contenu: <HistoriqueAdmin {...element} />,
});
