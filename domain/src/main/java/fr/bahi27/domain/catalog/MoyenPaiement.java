package fr.bahi27.domain.catalog;

/** Moyens de paiement qu'un artisan accepte : le client le paie directement, hors du site. */
public enum MoyenPaiement {
  VIREMENT,
  CARTE_SUR_PLACE,
  ESPECES,
  CHEQUE
}
