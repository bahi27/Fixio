package fr.bahi27.app.paiement;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.TypeEvenementPaiement;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Traduit un evenement Stripe deja authentifie. Le paiement est retrouve par notre identifiant
 * ({@code client_reference_id} de la session) ou par la reference Stripe du paiement.
 */
final class LectureEvenementStripe {

  private LectureEvenementStripe() {}

  static EvenementPaiement lire(ObjectMapper lecteur, String corps) {
    try {
      JsonNode racine = lecteur.readTree(corps);
      String id = texte(racine, "id");
      if (id == null) {
        throw new RegleMetierException("Evenement de paiement illisible");
      }
      return traduire(id, texte(racine, "type"), racine.path("data").path("object"));
    } catch (JacksonException illisible) {
      throw new RegleMetierException("Evenement de paiement illisible");
    }
  }

  private static EvenementPaiement traduire(String id, String type, JsonNode objet) {
    String paiementExterne = texte(objet, "payment_intent");
    return switch (type == null ? "" : type) {
      case "checkout.session.completed", "checkout.session.async_payment_succeeded" ->
          sessionPayee(id, objet, paiementExterne);
      case "charge.refunded" ->
          new EvenementPaiement(id, TypeEvenementPaiement.REMBOURSE, null, paiementExterne);
      case "charge.dispute.created" ->
          new EvenementPaiement(id, TypeEvenementPaiement.LITIGE, null, paiementExterne);
      default -> ignore(id);
    };
  }

  /** Une session terminee par un moyen differe (virement) n'est pas encore payee. */
  private static EvenementPaiement sessionPayee(String id, JsonNode session, String externe) {
    String reference = texte(session, "client_reference_id");
    if (!"paid".equals(texte(session, "payment_status")) || reference == null) {
      return ignore(id);
    }
    try {
      return new EvenementPaiement(
          id, TypeEvenementPaiement.PAYE, Long.valueOf(reference), externe);
    } catch (NumberFormatException etrangere) {
      return ignore(id);
    }
  }

  private static EvenementPaiement ignore(String id) {
    return new EvenementPaiement(id, TypeEvenementPaiement.IGNORE, null, null);
  }

  private static String texte(JsonNode noeud, String champ) {
    JsonNode valeur = noeud.get(champ);
    return valeur == null || valeur.isNull() ? null : valeur.asString();
  }
}
