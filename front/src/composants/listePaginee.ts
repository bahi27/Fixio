import { keepPreviousData, useQuery } from '@tanstack/react-query';
import type { Page } from '../api/schemas';
import { usePage } from './parametres';

/** Page courante d'une liste. La page précédente reste affichée pendant le chargement. */
export function useListePaginee<T>(cle: string[], lire: (page: number) => Promise<Page<T>>) {
  const page = usePage();
  return useQuery({
    queryKey: [...cle, page],
    queryFn: () => lire(page),
    placeholderData: keepPreviousData,
  });
}

/** Un seul paiement ou versement par mission : le numéro de la mission sert de clé de liste. */
export function identifierParMission<T extends { missionId: number }>(page: Page<T>) {
  return {
    ...page,
    elements: page.elements.map((element) => ({ ...element, id: element.missionId })),
  };
}
