package fr.bahi27.app.paiement;

import fr.bahi27.domain.payment.EtatCompteVersement;
import tools.jackson.databind.JsonNode;

/**
 * Etat d'un compte connecte Stripe (Accounts v2), lu sur la configuration {@code recipient} : seule
 * la capacite {@code stripe_balance.stripe_transfers} au statut {@code active} permet de recevoir
 * des transferts. Un statut absent ou inconnu n'est jamais lu comme actif.
 */
final class EtatCompteStripe {

  private EtatCompteStripe() {}

  static EtatCompteVersement lire(JsonNode compte) {
    String statut =
        compte
            .path("configuration")
            .path("recipient")
            .path("capabilities")
            .path("stripe_balance")
            .path("stripe_transfers")
            .path("status")
            .asString("");
    return switch (statut) {
      case "active" -> EtatCompteVersement.ACTIF;
      case "restricted", "rejected", "unsupported" -> EtatCompteVersement.RESTREINT;
      default -> EtatCompteVersement.EN_ATTENTE;
    };
  }
}
