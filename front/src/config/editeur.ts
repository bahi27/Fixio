/**
 * Informations sur l'éditeur et ses prestataires, lues par les pages légales, la page Contact et le pied
 * de page. « À REMPLIR » attend une information réelle : ne rien inventer.
 */
const A_REMPLIR = 'À REMPLIR';

export const EDITEUR = {
  adresseSite: 'https://coupdepro.com',
  contact: 'contact@coupdepro.com',
  raisonSociale: A_REMPLIR,
  formeJuridique: A_REMPLIR,
  siren: A_REMPLIR,
  siege: A_REMPLIR,
  directeurPublication: A_REMPLIR,
  mediateur: A_REMPLIR,
  conservationCompte: A_REMPLIR,
  limitesResponsabilite: A_REMPLIR,
  hebergeur: {
    nom: 'OVH SAS',
    adresse: '2 rue Kellermann, 59100 Roubaix, France',
    telephone: '1007',
  },
  /** Provisoire. Tant qu'il est hors de l'Union européenne, la page Confidentialité doit le dire. */
  lieuServeur: 'Sydney, Australie',
  serveurHorsUnionEuropeenne: true,
  envoiCourriels: 'Brevo',
  paiementEnLigne: 'pas encore activé',
} as const;
