import { z } from 'zod';
import { lireEuros, lireNombre, versInstant } from './format';
import { textes } from './textes';

/** Règles de saisie. Le serveur les vérifie aussi : ici, elles servent à répondre tout de suite. */

const { erreurs } = textes;
const JOURS_VALIDITE_MAX = 30;
const JOUR = 86_400_000;

export const texte = (maximum: number) =>
  z.string().trim().min(1, erreurs.obligatoire).max(maximum, erreurs.tropLong(maximum));

export const texteFacultatif = (maximum: number) =>
  z
    .string()
    .trim()
    .max(maximum, erreurs.tropLong(maximum))
    .transform((valeur) => valeur || null);

export const choix = z
  .string()
  .regex(/^\d+$/, erreurs.obligatoire)
  .transform((valeur) => Number(valeur));

export const euros = converti(lireEuros, erreurs.montant).refine((valeur) => valeur > 0, {
  error: erreurs.montant,
});

export const heures = converti(lireNombre, erreurs.nombre).refine((valeur) => valeur > 0, {
  error: erreurs.nombre,
});

export const annees = z
  .string()
  .trim()
  .regex(/^\d{1,2}$/, erreurs.entierPositif)
  .transform((valeur) => Number(valeur));

/** Un jour entier : l'heure retenue est donnée par la page. */
export const jourFutur = (heure: string) =>
  converti((valeur) => versInstant(valeur, heure), erreurs.date).refine(estFutur, {
    error: erreurs.dateFuture,
  });

export const dateHeureFuture = converti((valeur) => {
  const [jour = '', heure = ''] = valeur.split('T');
  return versInstant(jour, heure);
}, erreurs.date).refine(estFutur, { error: erreurs.dateFuture });

export const validiteOffre = jourFutur('23:59').refine(
  (instant) => Date.parse(instant) <= Date.now() + JOURS_VALIDITE_MAX * JOUR,
  { error: erreurs.validiteMax },
);

export const email = texte(255).pipe(z.email(erreurs.email));

export const nouveauMotDePasse = z
  .string()
  .min(12, erreurs.motDePasseCourt)
  .refine((valeur) => new TextEncoder().encode(valeur).length <= 72, {
    error: erreurs.motDePasseLong,
  })
  .refine((valeur) => valeur === valeur.trim(), { error: erreurs.motDePasseEspace });

export const siret = z
  .string()
  .transform((valeur) => valeur.replace(/\s/g, ''))
  .pipe(z.string().regex(/^\d{14}$/, erreurs.siret));

function estFutur(instant: string): boolean {
  return Date.parse(instant) > Date.now();
}

function converti<T>(lire: (valeur: string) => T | null, message: string) {
  return z.string().transform((valeur, contexte): T => {
    const lu = lire(valeur);
    if (lu !== null) return lu;
    contexte.addIssue({ code: 'custom', message });
    return z.NEVER;
  });
}
