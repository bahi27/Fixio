import { useEffect, useRef } from 'react';
import { useLocation } from 'react-router-dom';

/** Un lien vers une partie de page (`#messages`) y déplace la lecture. À poser sur son titre. */
export function useSectionVisee(id: string) {
  const titre = useRef<HTMLHeadingElement>(null);
  const { hash, key } = useLocation();
  useEffect(() => {
    if (hash === `#${id}`) titre.current?.focus();
  }, [hash, key, id]);
  return titre;
}
