package fr.bahi27.domain.payment;

/** Versement d'une mission a son artisan, apres la liberation des fonds. */
public enum StatutTransfert {
  /** Fonds liberes, compte de l'artisan pas encore actif. */
  EN_ATTENTE_COMPTE,
  /** Appel au prestataire reserve par une instance. */
  EN_COURS,
  /** L'appel a echoue : nouvelle tentative planifiee. */
  A_RELANCER,
  EFFECTUE,
  /** Annule chez le prestataire, ou paiement rembourse avant le transfert. */
  ANNULE
}
