import { useQuery } from '@tanstack/react-query';
import { NavLink } from 'react-router-dom';
import { compterNonLues } from '../api/echanges';
import { textes } from '../textes';
import { Icone } from './Icone';

const { navigation } = textes;

/** Lien vers les notifications ; un point signale les non lues. Relu chaque minute. */
export function Cloche() {
  const { data } = useQuery({
    queryKey: ['notifications-non-lues'],
    queryFn: compterNonLues,
    refetchInterval: 60_000,
  });
  const nombre = data?.nombre ?? 0;
  return (
    <NavLink to="/notifications" className="cloche">
      <Icone nom="cloche" />
      <span className="visuellement-cache">
        {navigation.notifications}
        {nombre > 0 && navigation.nonLues(nombre)}
      </span>
      {nombre > 0 && <span className="cloche-point" aria-hidden="true" />}
    </NavLink>
  );
}
