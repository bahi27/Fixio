package fr.bahi27.app.paiement;

import fr.bahi27.domain.payment.EtatCompteVersement;
import tools.jackson.databind.JsonNode;

/**
 * Etat d'un compte connecte Stripe, lu sur l'objet {@code account} : la capacite {@code transfers}
 * active suffit a recevoir des transferts ; des informations fournies sans elle veulent dire une
 * verification en cours ou un blocage.
 */
final class EtatCompteStripe {

  private EtatCompteStripe() {}

  static EtatCompteVersement lire(JsonNode compte) {
    if ("active".equals(compte.path("capabilities").path("transfers").asString(""))) {
      return EtatCompteVersement.ACTIF;
    }
    if (compte.path("details_submitted").asBoolean(false)) {
      return EtatCompteVersement.RESTREINT;
    }
    return EtatCompteVersement.EN_ATTENTE;
  }
}
