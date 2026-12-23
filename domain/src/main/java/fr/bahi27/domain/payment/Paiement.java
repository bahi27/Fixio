package fr.bahi27.domain.payment;

/**
 * Prestataire de paiement. La page de paiement et l'inscription des artisans sont hebergees chez
 * lui : aucune donnee de carte, d'identite ni bancaire ne passe par l'application. Chaque creation
 * porte une cle d'idempotence.
 */
public interface Paiement {

  /** Faux quand aucun prestataire n'est configure : aucun paiement n'est alors exige. */
  boolean actif();

  SessionPaiement ouvrir(DemandePaiement demande);

  /** Etat d'une session deja ouverte, relu chez le prestataire. */
  SessionLue lireSession(String session);

  /** Rend une session ouverte impayable ; PrestataireIndisponibleException si c'est refuse. */
  void expirerSession(String session);

  /** Remboursement integral du paiement chez le prestataire. */
  void rembourser(String paiementExterne, long montantCentimes, String cleIdempotence);

  /** Verifie la signature et lit l'evenement ; RegleMetierException si elle est fausse. */
  EvenementPaiement lireEvenement(String corps, String signature);

  /**
   * Cree le compte de versement d'un artisan ; rend son identifiant chez le prestataire. L'adresse
   * e-mail est exigee par le prestataire pour un compte qui recoit des transferts.
   */
  String creerCompteVersement(Long profilArtisanId, String email, String cleIdempotence);

  /** Lien a usage unique vers l'inscription de l'artisan chez le prestataire. */
  String lienActivation(String compteExterne, String urlRetour, String urlRafraichir);

  /** Etat du compte, relu chez le prestataire. */
  EtatCompteVersement etatCompte(String compteExterne);

  /** Transfere le montant au compte de l'artisan ; rend la reference du transfert. */
  String transferer(DemandeTransfert demande, String cleIdempotence);

  /** Annule integralement un transfert ; PrestataireIndisponibleException si c'est refuse. */
  void annulerTransfert(String transfertExterne, long montantCentimes, String cleIdempotence);
}
