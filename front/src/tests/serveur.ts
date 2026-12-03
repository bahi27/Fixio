import { vi } from 'vitest';

type Reponse = [statut: number, corps?: unknown, entetes?: Record<string, string>];

/** Appel reçu par le faux serveur. */
export interface Appel {
  methode: string;
  chemin: string;
  entetes: Headers;
  corps: unknown;
}

/**
 * Remplace fetch. Chaque clé « METHODE chemin » donne une réponse, ou une suite de réponses dont la
 * dernière se répète. Un appel non prévu fait échouer le test.
 */
export function fauxServeur(reponses: Record<string, Reponse | Reponse[]>): Appel[] {
  const appels: Appel[] = [];
  const suites = new Map(Object.entries(reponses).map(([cle, valeur]) => [cle, enSuite(valeur)]));
  vi.stubGlobal('fetch', (chemin: string, requete: RequestInit = {}) => {
    const methode = requete.method ?? 'GET';
    const corps = typeof requete.body === 'string' ? JSON.parse(requete.body) : requete.body;
    appels.push({ methode, chemin, entetes: new Headers(requete.headers), corps });
    const suite = suites.get(`${methode} ${chemin}`);
    const reponse = suite && suite.length > 1 ? suite.shift() : suite?.[0];
    return reponse ? repondre(reponse) : Promise.reject(new Error(`Imprévu : ${chemin}`));
  });
  return appels;
}

const enSuite = (valeur: Reponse | Reponse[]): Reponse[] =>
  Array.isArray(valeur[0]) ? [...(valeur as Reponse[])] : [valeur as Reponse];

function repondre([statut, contenu, entetes]: Reponse): Promise<Response> {
  const texte = contenu === undefined ? null : JSON.stringify(contenu);
  return Promise.resolve(new Response(texte, { status: statut, headers: entetes }));
}

export const refus = (
  message: string,
  validationErrors?: { field: string; message: string }[],
) => ({
  message,
  validationErrors,
});

export const pageDe = (...elements: unknown[]) => ({
  elements,
  page: 0,
  taille: 20,
  total: elements.length,
});

export const utilisateur = (role: 'CLIENT' | 'ARTISAN' | 'ADMIN') => ({
  id: 1,
  email: 'camille@exemple.fr',
  nom: 'Martin',
  prenom: 'Camille',
  telephone: null,
  role,
});
