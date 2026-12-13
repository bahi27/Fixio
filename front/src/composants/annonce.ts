import { createContext, useContext } from 'react';

interface Options {
  /** Page où afficher le message, si l'action en change. Par défaut : la page actuelle. */
  chemin?: string;
  ton?: 'reussite' | 'alerte';
}

/** Affiche un message en haut de la page. */
export type Annoncer = (texte: string, options?: Options) => void;

export const ContexteAnnonce = createContext<Annoncer>(() => undefined);

export const useAnnoncer = () => useContext(ContexteAnnonce);
