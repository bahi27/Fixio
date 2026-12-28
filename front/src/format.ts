/** Conversions entre ce que lit une personne et ce qu'échange l'API. */

const MINUTE = 60_000;
const JOUR = 24 * 60 * MINUTE;

const prix = new Intl.NumberFormat('fr-FR', { style: 'currency', currency: 'EUR' });
const jour = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'long' });
const jourEtHeure = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'long', timeStyle: 'short' });

const prixRond = new Intl.NumberFormat('fr-FR', {
  style: 'currency',
  currency: 'EUR',
  maximumFractionDigits: 0,
});
const jourCourt = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'short' });

export const formaterPrix = (centimes: number) => prix.format(centimes / 100);
/** Prix sans centimes quand il tombe juste : « 90 € » plutôt que « 90,00 € ». */
export const formaterPrixCourt = (centimes: number) =>
  (centimes % 100 === 0 ? prixRond : prix).format(centimes / 100);
/** Un seul montant depuis que le formulaire n'en demande qu'un ; les anciennes demandes ont deux. */
export function formaterBudget(minimum: number | null, maximum: number | null, sansBudget: string) {
  if (minimum === null || maximum === null) return sansBudget;
  if (minimum === maximum) return formaterPrixCourt(minimum);
  return `${formaterPrixCourt(minimum)} – ${formaterPrixCourt(maximum)}`;
}
export const formaterDateCourte = (iso: string) => jourCourt.format(new Date(iso));
export const formaterDate = (iso: string) => jour.format(new Date(iso));
export const formaterDateHeure = (iso: string) => jourEtHeure.format(new Date(iso));
const heure = new Intl.DateTimeFormat('fr-FR', { hour: 'numeric', minute: '2-digit' });
const jourSemaine = new Intl.DateTimeFormat('fr-FR', { weekday: 'long' });
const jourSemaineCourt = new Intl.DateTimeFormat('fr-FR', { weekday: 'short' });
const moisLong = new Intl.DateTimeFormat('fr-FR', { month: 'long' });
const jourEtMois = new Intl.DateTimeFormat('fr-FR', {
  weekday: 'long',
  day: 'numeric',
  month: 'long',
});

/** « 11 h » ou « 11 h 30 », comme on le dit. */
export function formaterHeure(iso: string): string {
  const [heures, minutes] = heure.format(new Date(iso)).split(':');
  return minutes === '00' ? `${Number(heures)} h` : `${Number(heures)} h ${minutes}`;
}

/** « Vendredi 8 janvier » */
export const formaterJour = (iso: string) => majuscule(jourEtMois.format(new Date(iso)));

/** Les trois morceaux de la pastille d'un rendez-vous : « VEN. », « 8 », « janvier ». */
export const morceauxDate = (iso: string) => {
  const quand = new Date(iso);
  return {
    jourSemaine: jourSemaineCourt.format(quand).toUpperCase(),
    jour: String(quand.getDate()),
    mois: moisLong.format(quand),
  };
};

/** « aujourd'hui », « hier », « dimanche » dans la semaine, puis « le 8 janv. ». */
export function formaterJourRelatif(iso: string, maintenant = new Date()): string {
  const ecart = Math.round((debutDuJour(maintenant) - debutDuJour(new Date(iso))) / JOUR);
  if (ecart <= 0) return 'aujourd’hui';
  if (ecart === 1) return 'hier';
  if (ecart < 7) return jourSemaine.format(new Date(iso));
  return `le ${formaterDateCourte(iso)}`;
}

/** « aujourd'hui », « demain », « vendredi » dans la semaine, puis « le 8 janv. ». */
export function formaterJourAVenir(iso: string, maintenant = new Date()): string {
  const ecart = Math.round((debutDuJour(new Date(iso)) - debutDuJour(maintenant)) / JOUR);
  if (ecart === 0) return 'aujourd’hui';
  if (ecart === 1) return 'demain';
  if (ecart > 1 && ecart < 7) return jourSemaine.format(new Date(iso));
  return `le ${formaterDateCourte(iso)}`;
}

const debutDuJour = (quand: Date) =>
  new Date(quand.getFullYear(), quand.getMonth(), quand.getDate()).getTime();

const majuscule = (texte: string) => texte.charAt(0).toUpperCase() + texte.slice(1);

/** 1.5 → « 1 h 30 », 0.5 → « 30 min ». */
export function formaterDuree(heures: number): string {
  const minutes = Math.round(heures * 60);
  const reste = minutes % 60;
  if (minutes < 60) return `${minutes} min`;
  return `${Math.floor(minutes / 60)} h${reste ? ` ${String(reste).padStart(2, '0')}` : ''}`;
}

/** « 1 250,50 » → 125050. Calcul sur les chiffres, sans arrondi de nombre à virgule. */
export function lireEuros(texte: string): number | null {
  const lu = /^(\d{1,7})(?:[.,](\d{1,2}))?$/.exec(texte.replace(/[\s€]/g, ''));
  if (!lu) return null;
  return Number(lu[1]) * 100 + Number((lu[2] ?? '').padEnd(2, '0'));
}

/** « 2,5 » → 2.5 */
export function lireNombre(texte: string): number | null {
  const propre = texte.replace(/\s/g, '').replace(',', '.');
  return /^\d{1,5}(\.\d{1,2})?$/.test(propre) ? Number(propre) : null;
}

/** Valeur d'un champ date (heure de la personne) vers un instant UTC. */
export function versInstant(date: string, heure: string): string | null {
  const instant = new Date(`${date}T${heure}`);
  return Number.isNaN(instant.getTime()) ? null : instant.toISOString();
}

/** Jour local dans n jours, au format des champs date. */
export function jourDans(jours: number): string {
  const maintenant = new Date(Date.now() + jours * JOUR);
  const local = new Date(maintenant.getTime() - maintenant.getTimezoneOffset() * MINUTE);
  return local.toISOString().slice(0, 10);
}
