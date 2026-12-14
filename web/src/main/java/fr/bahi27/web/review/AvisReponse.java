package fr.bahi27.web.review;

import fr.bahi27.domain.review.Avis;
import java.time.Instant;

/**
 * Avis vu par le client qui l'a donne, ou par l'artisan qui l'a recu : ni nom, ni identifiant du
 * client. Un test verrouille cette liste.
 */
public record AvisReponse(Long id, int note, String commentaire, Instant creeLe) {

  public static AvisReponse depuis(Avis avis) {
    return new AvisReponse(avis.getId(), avis.getNote(), avis.getCommentaire(), avis.getCreeLe());
  }
}
