package fr.bahi27.domain.payment;

/** Evenements qui agissent sur un paiement ; les autres sont acceptes et ignores. */
public enum TypeEvenementPaiement {
  PAYE,
  REMBOURSE,
  LITIGE,
  IGNORE
}
