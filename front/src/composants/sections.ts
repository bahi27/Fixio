import type { Role } from '../api/schemas';
import { textes } from '../textes';
import type { NomIcone } from './Icone';

const { sections: t } = textes;

interface PageDeSection {
  chemin: string;
  /** Titre de la page (h1) et libellé de son onglet. */
  titre: string;
  description: string;
}

/** Entrée du menu. Elle ouvre sa première page ; les suivantes sont des onglets. */
export interface Section {
  libelle: string;
  icone: NomIcone;
  description: string;
  pages: [PageDeSection, ...PageDeSection[]];
}

type Textes = readonly [titre: string, description: string];
const page = (chemin: string, [titre, description]: Textes): PageDeSection => ({
  chemin,
  titre,
  description,
});
const section = (
  [libelle, description]: Textes,
  icone: NomIcone,
  ...pages: Section['pages']
): Section => ({ libelle, icone, description, pages });

const { client, artisan, admin } = t;

/** Menu de chaque rôle. Une page absente d'ici reste accessible par un lien d'une autre page. */
export const SECTIONS: Record<Role, Section[]> = {
  CLIENT: [
    section(client.demandes, 'demandes', page('/demandes', client.demandes)),
    section(client.missions, 'missions', page('/missions', client.missions)),
  ],
  ARTISAN: [
    section(artisan.demandes, 'demandes', page('/artisan/demandes', artisan.demandes)),
    section(artisan.offres, 'offres', page('/artisan/offres', artisan.offres)),
    section(artisan.missions, 'missions', page('/artisan/missions', artisan.missions)),
    section(
      artisan.argent,
      'carte',
      page('/artisan/versements', artisan.versements),
      page('/artisan/paiements', artisan.paiements),
    ),
    section(artisan.profil, 'profil', page('/artisan/profil', artisan.profil)),
  ],
  ADMIN: [
    section(admin.verifications, 'verifie', page('/admin/artisans', admin.artisans)),
    section(admin.utilisateurs, 'utilisateur', page('/admin/comptes', admin.utilisateurs)),
    section(
      admin.activite,
      'demandes',
      page('/admin/demandes', admin.demandes),
      page('/admin/offres', admin.offres),
      page('/admin/missions', admin.missions),
      page('/admin/avis', admin.avis),
      page('/admin/messages', admin.messages),
    ),
    section(
      admin.argent,
      'carte',
      page('/admin/paiements', admin.paiements),
      page('/admin/versements', admin.versements),
      page('/admin/comptes-versement', admin.comptesVersement),
    ),
    section(admin.journal, 'boite', page('/admin/journal', admin.journal)),
  ],
};

/** La page `/demandes/12` appartient à la section de `/demandes`. */
export const contient = ({ pages }: Section, adresse: string): boolean =>
  pages.some(({ chemin }) => adresse === chemin || adresse.startsWith(`${chemin}/`));

const PAGES = Object.values(SECTIONS).flatMap((sections) => sections.flatMap(({ pages }) => pages));

/** Page décrite ici : son titre sert aussi au fil d'Ariane des pages de détail. */
export function pageDecrite(chemin: string): PageDeSection {
  const trouvee = PAGES.find((decrite) => decrite.chemin === chemin);
  if (!trouvee) throw new Error(`Page absente de sections.ts : ${chemin}`);
  return trouvee;
}
