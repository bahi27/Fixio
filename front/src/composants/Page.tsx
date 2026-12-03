import { useEffect, useRef } from 'react';
import type { ReactNode } from 'react';
import { textes } from '../textes';

let premiereVisite = true;

/** Cadre d'une page : un seul h1, qui prend le focus quand on change de page. */
export function Page({ titre, children }: { titre: string; children: ReactNode }) {
  const enTete = useRef<HTMLHeadingElement>(null);
  useEffect(() => {
    if (!premiereVisite) enTete.current?.focus();
    premiereVisite = false;
  }, []);
  useEffect(() => {
    document.title = `${titre} – ${textes.commun.marque}`;
  }, [titre]);
  return (
    <>
      <h1 ref={enTete} tabIndex={-1}>
        {titre}
      </h1>
      {children}
    </>
  );
}
