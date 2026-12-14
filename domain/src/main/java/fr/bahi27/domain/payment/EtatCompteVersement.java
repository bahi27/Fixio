package fr.bahi27.domain.payment;

/** Etat du compte de versement d'un artisan chez le prestataire ; seul ACTIF recoit des fonds. */
public enum EtatCompteVersement {
  /** Compte cree, informations pas encore fournies par l'artisan. */
  EN_ATTENTE,
  /** Transferts possibles. */
  ACTIF,
  /** Informations fournies, mais transferts pas ou plus possibles (verification, blocage). */
  RESTREINT
}
