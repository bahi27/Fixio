package fr.bahi27.domain.payment;

/**
 * Paiement reussi, tel que le prestataire le decrit : notre identifiant de paiement, sa session, sa
 * reference du paiement, le montant et la devise reellement encaisses.
 */
public record PaiementRecu(
    Long paiementId, String session, String paiementExterne, long montantCentimes, String devise) {

  public static final String DEVISE = "eur";

  /** Seul le prix attendu, en euros, confirme une mission. */
  public boolean estConformeA(long montantAttendu) {
    return montantCentimes == montantAttendu && DEVISE.equalsIgnoreCase(devise);
  }
}
