import { z } from 'zod';
import { lireEuros, lireNombre, versInstant } from './format';
import { textes } from './textes';

/** Règles de saisie. Le serveur les vérifie aussi : ici, elles servent à répondre tout de suite. */

const { erreurs } = textes;
const NOM_MIN = 2;
const JOURS_VALIDITE_MAX = 30;
export const TAILLE_PHOTO_MAX = 5 * 1024 * 1024;
const JOUR = 86_400_000;

export const texte = (maximum: number) =>
  z.string().trim().min(1, erreurs.obligatoire).max(maximum, erreurs.tropLong(maximum));

/** Nom affiché aux clients : le serveur exige au moins deux caractères. */
export const nomAffichage = (maximum: number) =>
  texte(maximum).refine((valeur) => valeur.length >= NOM_MIN, {
    error: erreurs.nomCourt(NOM_MIN),
  });

export const texteFacultatif = (maximum: number) =>
  z
    .string()
    .trim()
    .max(maximum, erreurs.tropLong(maximum))
    .transform((valeur) => valeur || null);

/** Présente seulement si le métier Autre est choisi : vide, elle est refusée. */
export const precisionMetier = texte(100)
  .optional()
  .transform((valeur) => valeur ?? null);

export const choix = z
  .string()
  .regex(/^\d+$/, erreurs.choixObligatoire)
  .transform((valeur) => Number(valeur));

export const euros = converti(lireEuros, erreurs.montant).refine((valeur) => valeur > 0, {
  error: erreurs.montant,
});

/** Vide, il vaut null. */
export const eurosFacultatif = z.union([z.literal('').transform(() => null), euros]);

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

/** Photos choisies. Un champ laissé vide envoie un fichier vide : il est ignoré. */
export const photos = z
  .array(z.instanceof(File))
  .transform((fichiers) => fichiers.filter((fichier) => fichier.size > 0))
  .refine((fichiers) => fichiers.every(({ size }) => size <= TAILLE_PHOTO_MAX), {
    error: erreurs.photoTropGrosse,
  });

const FORMATS_DOCUMENT = ['image/jpeg', 'image/png', 'application/pdf'];

/** Document de vérification : un seul fichier, 5 Mo, JPEG, PNG ou PDF. Le serveur lit son contenu. */
export const documentVerification = z
  .array(z.instanceof(File))
  .transform((fichiers) => fichiers.find((fichier) => fichier.size > 0))
  .refine((fichier) => fichier !== undefined, { error: erreurs.documentManquant })
  .refine((fichier) => !fichier || fichier.size <= TAILLE_PHOTO_MAX, {
    error: erreurs.documentTropGros,
  })
  .refine((fichier) => !fichier || FORMATS_DOCUMENT.includes(fichier.type), {
    error: erreurs.documentFormat,
  })
  .transform((fichier) => fichier as File);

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
