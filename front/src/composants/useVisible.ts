import { useEffect, useRef, useState } from 'react';
import type { RefObject } from 'react';

/**
 * Devient vrai quand l'élément approche de l'écran, et le reste. Une carte ne charge sa photo qu'à ce
 * moment : une longue liste ne lance pas une requête par élément d'un seul coup.
 */
export function useVisible<T extends Element>(): [RefObject<T>, boolean] {
  const cible = useRef<T>(null);
  const [visible, setVisible] = useState(false);
  useEffect(() => {
    const element = cible.current;
    if (!element || visible || typeof IntersectionObserver === 'undefined') return;
    const observateur = new IntersectionObserver(
      (entrees) => {
        if (entrees.some((entree) => entree.isIntersecting)) setVisible(true);
      },
      { rootMargin: '200px' },
    );
    observateur.observe(element);
    return () => observateur.disconnect();
  }, [visible]);
  return [cible, visible];
}
