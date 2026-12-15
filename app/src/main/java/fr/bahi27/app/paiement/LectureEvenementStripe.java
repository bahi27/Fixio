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
    String nom = type == null ? "" : type;
    if (nom.startsWith("charge.dispute.")) {
      return new EvenementPaiement(id, TypeEvenementPaiement.LITIGE, null, paiementExterne);
    }
    return switch (nom) {
      case "checkout.session.completed", "checkout.session.async_payment_succeeded" ->
          sessionPayee(id, objet, paiementExterne);
      case "charge.refunded" ->
          total(objet, "refunded")
              ? new EvenementPaiement(id, TypeEvenementPaiement.REMBOURSE, null, paiementExterne)
              : ignore(id);
      case "account.updated" -> compte(id, objet);
      case "transfer.created" -> transfert(id, TypeEvenementPaiement.TRANSFERT_CREE, objet);
      case "transfer.reversed" ->
          total(objet, "reversed")
              ? transfert(id, TypeEvenementPaiement.TRANSFERT_ANNULE, objet)
              : ignore(id);
      default -> ignore(id);
    };
  }

  /**
   * Stripe envoie le meme evenement pour un montant partiel (fait depuis son tableau de bord) : le
   * paiement ou le transfert garde alors son etat chez nous.
   */
  private static boolean total(JsonNode objet, String champ) {
    return objet.path(champ).asBoolean(false);
  }

  /** Compte connecte d'un artisan : son etat est relu sur l'objet de l'evenement. */
  private static EvenementPaiement compte(String id, JsonNode compte) {
    EvenementPaiement.Connect connect =
        new EvenementPaiement.Connect(
            texte(compte, "id"), EtatCompteStripe.lire(compte), null, null);
    return new EvenementPaiement(id, TypeEvenementPaiement.COMPTE_MIS_A_JOUR, null, null, connect);
  }

  /** Transfert : notre identifiant est dans ses metadonnees, s'il vient de nous. */
  private static EvenementPaiement transfert(
      String id, TypeEvenementPaiement type, JsonNode transfert) {
    Long transfertId;
    try {
      String reference = texte(transfert.path("metadata"), "transfert_id");
      transfertId = reference == null ? null : Long.valueOf(reference);
    } catch (NumberFormatException etrangere) {
      transfertId = null;
    }
    EvenementPaiement.Connect connect =
        new EvenementPaiement.Connect(
            texte(transfert, "destination"), null, texte(transfert, "id"), transfertId);
    return new EvenementPaiement(id, type, null, null, connect);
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
