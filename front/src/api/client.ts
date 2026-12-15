import { z } from 'zod';
import { textes } from '../textes';
import { ErreurApi, erreurDepuis } from './erreurs';

type Methode = 'GET' | 'POST' | 'PUT' | 'DELETE';

interface Options<T> {
  /** Forme attendue de la réponse : une réponse différente est une erreur, jamais une surprise. */
  schema: z.ZodType<T>;
  corps?: unknown;
  entetes?: Record<string, string>;
  /** Connexion et inscription : il n'y a pas encore de session. */
  sansSession?: boolean;
}

/** Réponse sans contenu (204). */
export const rien = z.undefined();

const schemaCsrf = z.object({ jetonCsrf: z.string() });

let jetonCsrf: string | null = null;
let signalerSessionPerdue: () => void = () => undefined;

/** Appelé quand le serveur ne reconnaît plus la session, pour revenir à la connexion. */
export function surSessionPerdue(action: () => void): void {
  signalerSessionPerdue = action;
}

/** Le jeton CSRF appartient à une session : il change à chaque connexion. */
export function oublierJetonCsrf(): void {
  jetonCsrf = null;
}

/** Seule porte vers l'API. Le cookie de session part tout seul, aucun script ne peut le lire. */
export async function appeler<T>(
  methode: Methode,
  chemin: string,
  options: Options<T>,
): Promise<T> {
  const protegee = methode !== 'GET' && !options.sansSession;
  let reponse = await envoyer(methode, chemin, options, protegee);
  if (protegee && reponse.status === 403 && (await jetonCsrfARenouveler())) {
    reponse = await envoyer(methode, chemin, options, protegee);
  }
  if (!reponse.ok) throw await refus(reponse, options);
  return valider(reponse, options.schema);
}

async function envoyer<T>(
  methode: Methode,
  chemin: string,
  options: Options<T>,
  protegee: boolean,
): Promise<Response> {
  const entetes = new Headers({ Accept: 'application/json', ...options.entetes });
  if (protegee) entetes.set('X-CSRF-Token', await lireJetonCsrf());
  const fichier = options.corps instanceof FormData;
  if (options.corps !== undefined && !fichier) entetes.set('Content-Type', 'application/json');
  const corps = fichier ? (options.corps as FormData) : JSON.stringify(options.corps);
  return joindre(chemin, {
    method: methode,
    credentials: 'same-origin',
    headers: entetes,
    body: corps,
  });
}

async function joindre(chemin: string, requete: RequestInit): Promise<Response> {
  try {
    return await fetch(chemin, requete);
  } catch {
    throw new ErreurApi(0, textes.erreurs.reseau);
  }
}

async function lireJetonCsrf(): Promise<string> {
  if (jetonCsrf === null) {
    const reponse = await joindre('/api/csrf', { credentials: 'same-origin' });
    if (!reponse.ok) throw await refus(reponse, {});
    jetonCsrf = (await valider(reponse, schemaCsrf)).jetonCsrf;
  }
  return jetonCsrf;
}

/** Une reconnexion dans un autre onglet change le jeton : un 403 peut venir de là. */
async function jetonCsrfARenouveler(): Promise<boolean> {
  const ancien = jetonCsrf;
  oublierJetonCsrf();
  return (await lireJetonCsrf()) !== ancien;
}

async function refus(reponse: Response, options: { sansSession?: boolean }): Promise<ErreurApi> {
  if (reponse.status === 401 && !options.sansSession) signalerSessionPerdue();
  return erreurDepuis(reponse);
}

async function valider<T>(reponse: Response, schema: z.ZodType<T>): Promise<T> {
  const corps: unknown =
    reponse.status === 204 ? undefined : await reponse.json().catch(() => null);
  const resultat = schema.safeParse(corps);
  if (!resultat.success) throw new ErreurApi(reponse.status, textes.erreurs.inattendue);
  return resultat.data;
}

/** Filtres lus dans l'adresse : seuls les critères renseignés partent au serveur. */
export type Filtres = Record<string, string>;

export const cheminFiltre = (racine: string, filtres: Filtres, page: number) =>
  `${racine}?${new URLSearchParams({ ...filtres, page: String(page) }).toString()}`;
