package fr.bahi27.domain.payment;

/**
 * Evenement signe recu du prestataire. {@code paiementId} est notre identifiant, renvoye par le
 * prestataire dans les metadonnees ; {@code paiementExterne} est sa reference du paiement ; {@code
 * connect} porte ce qui concerne les comptes et transferts des artisans, nul sinon ; {@code recu}
 * decrit un paiement reussi (type PAYE), nul sinon.
 */
public record EvenementPaiement(
    String id,
    TypeEvenementPaiement type,
    Long paiementId,
    String paiementExterne,
    Connect connect,
    PaiementRecu recu) {

  /**
   * Compte de l'artisan, dont l'etat est relu chez le prestataire plutot que lu dans l'evenement ;
   * transfert par sa reference chez le prestataire et par notre identifiant, renvoye dans ses
   * metadonnees.
   */
  public record Connect(String compteExterne, String transfertExterne, Long transfertId) {}

  /** Evenement d'un paiement de client. */
  public EvenementPaiement(
      String id, TypeEvenementPaiement type, Long paiementId, String paiementExterne) {
    this(id, type, paiementId, paiementExterne, null, null);
  }

  /** Evenement d'un compte ou d'un transfert d'artisan. */
  public EvenementPaiement(String id, TypeEvenementPaiement type, Connect connect) {
    this(id, type, null, null, connect, null);
  }

  /** Paiement reussi du client. */
  public static EvenementPaiement paye(String id, PaiementRecu recu) {
    return new EvenementPaiement(
        id, TypeEvenementPaiement.PAYE, recu.paiementId(), recu.paiementExterne(), null, recu);
  }
}
