import { useQuery } from '@tanstack/react-query';
import { lireMetiers } from '../api/metiers';
import type { Metiers } from '../api/metiers';

/** Le catalogue change rarement : une lecture par heure suffit. */
export function useMetiers() {
  return useQuery({ queryKey: ['metiers'], queryFn: lireMetiers, staleTime: 3_600_000 });
}

export function nomMetier(metiers: Metiers | undefined, id: number): string {
  return metiers?.specialites.find((specialite) => specialite.id === id)?.nom ?? '…';
}
