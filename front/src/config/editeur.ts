/**
 * Informations sur l'éditeur et ses prestataires, lues par les pages légales, la page Contact et le pied
 * de page. L'éditeur est un particulier, à titre non professionnel : il reste anonyme et seul l'hébergeur
 * est nommé (loi du 21 juin 2004, article 1-1). Si le site devient une activité professionnelle, cet
 * anonymat n'est plus permis : ajouter ici le nom, l'adresse et le SIREN, et les afficher.
 */
export const EDITEUR = {
  adresseSite: 'https://coupdepro.com',
  contact: 'contact@coupdepro.com',
  hebergeur: {
    nom: 'OVH SAS',
    adresse: '2 rue Kellermann, 59100 Roubaix, France',
    telephone: '1007',
  },
  /** Provisoire. Tant qu'il est hors de l'Union européenne, la page Confidentialité doit le dire. */
  lieuServeur: 'Sydney, Australie',
  serveurHorsUnionEuropeenne: true,
  envoiCourriels: 'Brevo',
} as const;
