import { useSyncExternalStore } from 'react';

/** Même seuil que les pages de détail dans `styles/detail.css`. */
const SEUIL = '(width > 56rem)';

const suivre = (prevenir: () => void) => {
  const ecran = window.matchMedia(SEUIL);
  ecran.addEventListener('change', prevenir);
  return () => ecran.removeEventListener('change', prevenir);
};

export const useGrandEcran = () =>
  useSyncExternalStore(suivre, () => window.matchMedia(SEUIL).matches);
