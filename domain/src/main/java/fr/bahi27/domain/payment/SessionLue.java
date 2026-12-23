package fr.bahi27.domain.payment;

/**
 * Session de paiement relue chez le prestataire avant d'en ouvrir une autre, ou au retour du
 * client. {@code url} n'existe que pour une session ouverte ; {@code recu} que pour une session
 * payee.
 */
public record SessionLue(String id, Etat etat, String url, PaiementRecu recu) {

  /** OUVERTE : encore payable. EN_COURS : terminee, paiement differe pas encore regle. */
  public enum Etat {
    OUVERTE,
    PAYEE,
    EN_COURS,
    EXPIREE
  }
}
