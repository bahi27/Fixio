import { useEffect, useRef } from 'react';
import { useLocation } from 'react-router-dom';
import { textes } from '../textes';

let premiereVisite = true;

/**
 * Titre de l'onglet, et focus sur le h1 quand on change de page. À poser sur le h1. Une adresse qui vise
 * une section (`#offres`) garde le focus pour cette section.
 */
export function useTitrePage(titre: string) {
  const enTete = useRef<HTMLHeadingElement>(null);
  const viseUneSection = useRef(useLocation().hash !== '');
  useEffect(() => {
    if (!premiereVisite && !viseUneSection.current) enTete.current?.focus();
    premiereVisite = false;
  }, []);
  useEffect(() => {
    document.title = `${titre} | ${textes.commun.marque}`;
  }, [titre]);
  return enTete;
}
