package fr.bahi27.domain.payment;

/**
 * Evenement signe recu du prestataire. {@code paiementId} est notre identifiant, renvoye par le
 * prestataire dans les metadonnees ; {@code paiementExterne} est sa reference du paiement ; {@code
 * connect} porte ce qui concerne les comptes et transferts des artisans, nul sinon.
 */
public record EvenementPaiement(
    String id,
    TypeEvenementPaiement type,
    Long paiementId,
    String paiementExterne,
    Connect connect) {

  /**
   * Compte de l'artisan et son etat lu dans l'evenement ; transfert par sa reference chez le
   * prestataire et par notre identifiant, renvoye dans ses metadonnees.
   */
  public record Connect(
      String compteExterne, EtatCompteVersement etat, String transfertExterne, Long transfertId) {}

  /** Evenement d'un paiement de client. */
  public EvenementPaiement(
      String id, TypeEvenementPaiement type, Long paiementId, String paiementExterne) {
    this(id, type, paiementId, paiementExterne, null);
  }
}
