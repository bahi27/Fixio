import { useQuery } from '@tanstack/react-query';
import { NavLink } from 'react-router-dom';
import { compterNonLues } from '../api/echanges';
import { textes } from '../textes';
import { Icone } from './Icone';

const { navigation } = textes;

/** Lien vers les notifications, avec le nombre de non lues ; relu chaque minute. */
export function Cloche() {
  const { data } = useQuery({
    queryKey: ['notifications-non-lues'],
    queryFn: compterNonLues,
    refetchInterval: 60_000,
  });
  const nombre = data?.nombre ?? 0;
  return (
    <NavLink to="/notifications" className="lien-menu cloche">
      <Icone nom="cloche" />
      <span className="cloche-libelle">
        {navigation.notifications}
        {nombre > 0 && <span className="visuellement-cache">{navigation.nonLues(nombre)}</span>}
      </span>
      <Pastille nombre={nombre} />
    </NavLink>
  );
}

function Pastille({ nombre }: { nombre: number }) {
  if (nombre === 0) return null;
  return (
    <span className="pastille" aria-hidden="true">
      {nombre > 99 ? '99+' : nombre}
    </span>
  );
}
