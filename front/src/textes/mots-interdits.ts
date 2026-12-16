/**
 * Mots techniques qu'un visiteur, un client ou un artisan ne doit jamais lire. Les écrans
 * d'administration et les pages légales gardent les leurs. Seule autre exception : « Numéro SIRET »,
 * à l'inscription de l'artisan.
 */
export const MOTS_INTERDITS = [
  'GPS',
  'EXIF',
  'métadonnées',
  'SIRET',
  'séquestre',
  'escrow',
  'webhook',
  'token',
  'jeton',
  'hash',
  'CSRF',
  'API',
  'payout',
  'KYC',
  'Stripe Connect',
  'ClamAV',
  'antivirus',
  'quota',
  'rate limit',
  'limite de débit',
  'audit',
  'log',
  'JSON',
  'HTTP',
  'null',
  'undefined',
  'exception',
] as const;

/** Mots entiers seulement : « logo » ou « exceptionnel » restent permis. */
const MOTIF = new RegExp(
  `(?<![\\p{L}\\p{N}])(${MOTS_INTERDITS.join('|')})s?(?![\\p{L}\\p{N}])`,
  'giu',
);

export const motsInterditsDans = (texte: string): string[] => texte.match(MOTIF) ?? [];
