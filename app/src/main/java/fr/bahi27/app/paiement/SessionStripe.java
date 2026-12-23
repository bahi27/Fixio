package fr.bahi27.app.paiement;

import fr.bahi27.domain.payment.PaiementRecu;
import fr.bahi27.domain.payment.SessionLue;
import tools.jackson.databind.JsonNode;

/**
 * Session Checkout de Stripe, lue sur l'objet {@code checkout.session} : sa reponse a une lecture
 * comme le contenu de ses evenements. {@code status} vaut open, complete ou expired ; une session
 * complete n'est payee que si {@code payment_status} vaut paid (un virement peut etre en attente).
 */
final class SessionStripe {

  private SessionStripe() {}

  static SessionLue lire(JsonNode session) {
    String id = session.path("id").asString("");
    return switch (session.path("status").asString("")) {
      case "open" -> new SessionLue(id, SessionLue.Etat.OUVERTE, texte(session, "url"), null);
      case "expired" -> new SessionLue(id, SessionLue.Etat.EXPIREE, null, null);
      default ->
          estPayee(session)
              ? new SessionLue(id, SessionLue.Etat.PAYEE, null, recu(session))
              : new SessionLue(id, SessionLue.Etat.EN_COURS, null, null);
    };
  }

  static boolean estPayee(JsonNode session) {
    return "complete".equals(session.path("status").asString(""))
        && "paid".equals(session.path("payment_status").asString(""));
  }

  /** Montant et devise reellement payes, que le service compare au prix attendu. */
  static PaiementRecu recu(JsonNode session) {
    return new PaiementRecu(
        notreReference(session),
        texte(session, "id"),
        texte(session, "payment_intent"),
        session.path("amount_total").asLong(-1),
        session.path("currency").asString(""));
  }

  /** Notre identifiant de paiement, ou nul pour une session qui ne vient pas de nous. */
  private static Long notreReference(JsonNode session) {
    String reference = texte(session, "client_reference_id");
    if (reference == null || !reference.matches("\\d{1,18}")) {
      return null;
    }
    return Long.valueOf(reference);
  }

  private static String texte(JsonNode noeud, String champ) {
    JsonNode valeur = noeud.get(champ);
    return valeur == null || valeur.isNull() ? null : valeur.asString();
  }
}
