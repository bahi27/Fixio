import { createContext, useContext } from 'react';

/** Donné par LigneModifiable au formulaire qu'elle contient, pour se refermer une fois enregistré. */
export const FermetureLigne = createContext<() => void>(() => undefined);

export const useFermerLigne = () => useContext(FermetureLigne);
