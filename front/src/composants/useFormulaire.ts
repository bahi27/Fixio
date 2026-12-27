import { createContext, useState } from 'react';
import type { FormEvent } from 'react';
import { useMutation } from '@tanstack/react-query';
import type { z } from 'zod';
import { ErreurApi, messageDe } from '../api/erreurs';

export type Erreurs = Record<string, string>;

export interface EtatFormulaire {
  erreurs: Erreurs;
  /** Erreur qui ne concerne pas un champ précis. */
  generale: string | null;
  enCours: boolean;
  soumettre: (evenement: FormEvent<HTMLFormElement>) => void;
}

/** Donne à chaque champ son erreur, sans la passer de main en main. */
export const ContexteErreurs = createContext<Erreurs>({});

/** Les champs portent les noms de l'API : une erreur du serveur retrouve seule son champ. */
export function useFormulaire<S extends z.ZodType>(
  schema: S,
  envoyer: (valeurs: z.output<S>) => Promise<unknown>,
): EtatFormulaire {
  const [saisie, setSaisie] = useState<Erreurs>({});
  const envoi = useMutation({ mutationFn: envoyer });
  const soumettre = (evenement: FormEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    if (envoi.isPending) return;
    const lu = schema.safeParse(lireChamps(evenement.currentTarget));
    setSaisie(lu.success ? {} : erreursParChamp(lu.error));
    if (lu.success) envoi.mutate(lu.data);
    else envoi.reset();
  };
  const serveur = envoi.error instanceof ErreurApi ? envoi.error.champs : {};
  const surChamps = Object.keys(serveur).length > 0;
  const generale = envoi.error && !surChamps ? messageDe(envoi.error) : null;
  return { erreurs: surChamps ? serveur : saisie, generale, enCours: envoi.isPending, soumettre };
}

export function lireChamps(formulaire: HTMLFormElement): Record<string, unknown> {
  const donnees = new FormData(formulaire);
  const noms = [...new Set(donnees.keys())];
  return Object.fromEntries(
    noms.map((nom) => {
      const valeurs = donnees.getAll(nom);
      return [nom, valeurs[0] instanceof File ? valeurs : valeurs[0]];
    }),
  );
}

export function erreursParChamp(erreur: z.ZodError): Erreurs {
  const erreurs: Erreurs = {};
  for (const { path, message } of erreur.issues) erreurs[String(path[0])] ??= message;
  return erreurs;
}
