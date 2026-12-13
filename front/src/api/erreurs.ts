import { z } from 'zod';
import { textes } from '../textes';

const corpsErreur = z.object({
  message: z.string(),
  validationErrors: z
    .array(z.object({ field: z.string(), message: z.string() }))
    .nullish()
    .transform((erreurs) => erreurs ?? []),
});

type CorpsErreur = z.infer<typeof corpsErreur>;

/** Refus du serveur ou panne de réseau (statut 0), avec un message prêt à afficher. */
export class ErreurApi extends Error {
  constructor(
    readonly statut: number,
    message: string,
    readonly champs: Record<string, string> = {},
  ) {
    super(message);
    this.name = 'ErreurApi';
  }
}

export async function erreurDepuis(reponse: Response): Promise<ErreurApi> {
  const corps = corpsErreur.safeParse(await reponse.json().catch(() => null));
  const details = corps.success ? corps.data : { message: '', validationErrors: [] };
  const champs = details.validationErrors.map((erreur) => [erreur.field, traduire(erreur.message)]);
  return new ErreurApi(
    reponse.status,
    messagePour(reponse, details),
    Object.fromEntries(champs) as Record<string, string>,
  );
}

export function messageDe(erreur: unknown): string {
  return erreur instanceof ErreurApi ? erreur.message : textes.erreurs.inattendue;
}

function messagePour(reponse: Response, corps: CorpsErreur): string {
  const statut = reponse.status;
  if (statut === 429) return messageAttente(reponse, corps.message);
  if (statut >= 500) return textes.erreurs.serveur;
  const fixes: Record<number, string> = {
    401: textes.erreurs.sessionExpiree,
    403: textes.erreurs.interdit,
    404: textes.erreurs.introuvable,
    409: textes.erreurs.conflit,
    413: textes.erreurs.fichierTropGros,
  };
  return fixes[statut] ?? traduire(corps.message);
}

/** Quota atteint : le serveur explique quoi fermer. Débit dépassé : on indique le temps d'attente. */
function messageAttente(reponse: Response, message: string): string {
  if (message.startsWith('Vous avez')) return traduire(message);
  const secondes = Number(reponse.headers.get('Retry-After') ?? '60');
  const attente =
    secondes < 60
      ? textes.erreurs.secondes(secondes)
      : textes.erreurs.minutes(Math.ceil(secondes / 60));
  return textes.erreurs.tropDeRequetes(attente);
}

function traduire(message: string): string {
  return textes.serveur[message] ?? (message || textes.erreurs.inattendue);
}
