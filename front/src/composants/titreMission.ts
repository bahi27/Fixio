import type { Mission } from '../api/schemas';
import { formaterHeure, formaterJourAVenir } from '../format';
import { textes } from '../textes';

const { missions: t } = textes;

/** Qui voit la page, et le nom de l'autre participant quand le serveur l'envoie. */
export interface PointDeVue {
  cote: 'clients' | 'artisans';
  autre: string | null;
}

/** Le titre dit où en est la mission : « Léa passe vendredi à 11 h », « Travaux terminés »… */
export function titreMission(mission: Mission, { cote, autre }: PointDeVue): string {
  const phrases = cote === 'clients' ? t.titres.client : t.titres.artisan;
  if (mission.statut === 'ANNULEE') return t.titres.annulee;
  if (mission.statut === 'TERMINEE') return t.titres.terminee;
  if (mission.statut === 'EN_COURS') return phrases.enCours(autre);
  if (!mission.datePlanifiee) return phrases.aFixer(autre);
  const date = mission.datePlanifiee;
  return phrases.prevue(autre, formaterJourAVenir(date), formaterHeure(date));
}

/**
 * Étapes franchies, de 1 à 4 : artisan choisi, rendez-vous pris, travaux faits, avis donné.
 * Zéro pour une mission annulée : la barre d'avancement disparaît.
 */
export function etapesFaites(mission: Mission, avisDonne: boolean): number {
  if (mission.statut === 'ANNULEE') return 0;
  if (mission.statut === 'TERMINEE') return avisDonne ? 4 : 3;
  return mission.datePlanifiee ? 2 : 1;
}
