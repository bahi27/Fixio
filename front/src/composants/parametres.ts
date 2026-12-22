import { useParams, useSearchParams } from 'react-router-dom';

/** Page demandée dans l'adresse : `?page=1` est la première, l'API compte depuis 0. */
export function usePage(): number {
  const [parametres] = useSearchParams();
  const lue = Number(parametres.get('page') ?? '1');
  return Number.isSafeInteger(lue) && lue > 0 ? lue - 1 : 0;
}

/** Identifiant de l'adresse. Une valeur illisible devient 0, que le serveur ne connaît pas. */
export function useIdentifiant(nom = 'id'): number {
  const lu = useParams()[nom] ?? '';
  return /^\d{1,15}$/.test(lu) ? Number(lu) : 0;
}
