package fr.bahi27.domain.payment;

/**
 * Prestataire de paiement. La page de paiement est hebergee chez lui : aucune donnee de carte ne
 * passe par l'application. Chaque appel sortant porte une cle d'idempotence.
 */
public interface Paiement {

  /** Faux quand aucun prestataire n'est configure : aucun paiement n'est alors exige. */
  boolean actif();

  SessionPaiement ouvrir(DemandePaiement demande);

  /** Remboursement integral du paiement chez le prestataire. */
  void rembourser(String paiementExterne, long montantCentimes, String cleIdempotence);

  /** Verifie la signature et lit l'evenement ; RegleMetierException si elle est fausse. */
  EvenementPaiement lireEvenement(String corps, String signature);
}
