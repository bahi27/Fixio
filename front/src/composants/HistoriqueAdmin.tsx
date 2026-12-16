import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireJournal } from '../api/admin';
import type { EvenementAudit } from '../api/schemas';
import { textes } from '../textes';
import { Chronologie } from './Chronologie';
import type { Evenement } from './Chronologie';
import { Donnees } from './Donnees';
import { HistoriqueDetail } from './SectionDetail';

const { detail: t, journal } = textes;

interface Proprietes {
  /** Type d'élément, tel que le journal l'enregistre. */
  cible: 'PAIEMENT' | 'UTILISATEUR' | 'PROFIL_ARTISAN';
  cibleId: number;
  /** Création de l'élément, que le journal n'enregistre pas. */
  creation: Evenement;
}

/** Dernières actions du journal sur un élément, avec leur auteur. */
export function HistoriqueAdmin({ cible, cibleId, creation }: Proprietes) {
  const filtres = { cible, cibleId: String(cibleId) };
  const requete = useQuery({
    queryKey: ['journal', filtres, 0],
    queryFn: () => lireJournal(filtres, 0),
  });
  return (
    <HistoriqueDetail>
      <Donnees requete={requete}>
        {({ elements, total }) => (
          <>
            <Chronologie evenements={[creation, ...elements.map(versEvenement)]} />
            {total > 0 && <Link to={cheminJournal(filtres)}>{t.toutLeJournal}</Link>}
          </>
        )}
      </Donnees>
    </HistoriqueDetail>
  );
}

export const cheminJournal = (filtres: Record<string, string>) =>
  `/admin/journal?${new URLSearchParams(filtres).toString()}`;

const versEvenement = ({ creeLe, action, acteurId }: EvenementAudit): Evenement => ({
  date: creeLe,
  quoi: journal.actions[action] ?? action,
  qui: acteurId === null ? journal.systeme : t.compte(acteurId),
});
