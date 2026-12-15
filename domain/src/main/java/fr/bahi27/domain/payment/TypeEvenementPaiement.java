package fr.bahi27.domain.payment;

/**
 * Evenements qui agissent sur un paiement ou un versement ; les autres sont acceptes et ignores.
 */
public enum TypeEvenementPaiement {
  PAYE,
  REMBOURSE,
  LITIGE,
  /** Etat du compte de versement d'un artisan change. */
  COMPTE_MIS_A_JOUR,
  /** Transfert cree chez le prestataire : rattrape un transfert fait mais pas enregistre. */
  TRANSFERT_CREE,
  /** Transfert annule chez le prestataire. */
  TRANSFERT_ANNULE,
  IGNORE
}
