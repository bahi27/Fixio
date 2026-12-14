package fr.bahi27.web.payment;

import fr.bahi27.domain.payment.CompteVersement;
import java.time.Instant;

/**
 * Compte de versement vu par son artisan : seulement son etat. {@code etat} est null tant que
 * l'artisan n'a pas demande a recevoir ses paiements ; {@code enLigne} dit si le site le propose.
 */
public record CompteVersementReponse(boolean enLigne, String etat, Instant etatLe) {

  public static CompteVersementReponse depuis(boolean enLigne, CompteVersement compte) {
    if (compte == null) {
      return new CompteVersementReponse(enLigne, null, null);
    }
    return new CompteVersementReponse(enLigne, compte.getEtat().name(), compte.getEtatLe());
  }
}
