import type { Cote } from '../api/echanges';
import type { Mission, Paiement } from '../api/schemas';
import { textes } from '../textes';
import type { Evenement } from './Chronologie';

const { missions, detail } = textes;
const t = missions.etapes;

/** Changements d'état connus de la mission et de son paiement, vus par l'un des participants. */
export function historiqueMission(
  mission: Mission,
  paiement: Paiement | null | undefined,
  cote: Cote,
): Evenement[] {
  const client = cote === 'clients' ? detail.vous : missions.client;
  const artisan = cote === 'artisans' ? detail.vous : missions.artisan;
  const { statut, datePlanifiee, dateFin, motifAnnulation } = mission;
  const annulee = statut === 'ANNULEE';
  const fin = annulee ? t.annulee : t.fin;
  const auteurFin = annulee ? (motifAnnulation ? detail.equipe : undefined) : artisan;
  return dates([
    [mission.creeLe, t.creee, client],
    [paiement?.payeLe, t.payee, client],
    [statut === 'PLANIFIEE' ? datePlanifiee : null, t.planifiee, artisan],
    [mission.dateDebut, t.debut, artisan],
    [dateFin, fin, auteurFin],
    [paiement?.clotureLe, paiement?.statut === 'REMBOURSE' ? t.rembourse : t.versement],
  ]);
}

/** Garde les lignes dont la date est connue. */
export const dates = (
  lignes: [date: string | null | undefined, quoi: string, qui?: string][],
): Evenement[] => lignes.flatMap(([date, quoi, qui]) => (date ? [{ date, quoi, qui }] : []));
