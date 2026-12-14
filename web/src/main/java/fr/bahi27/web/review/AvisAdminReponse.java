package fr.bahi27.web.review;

import fr.bahi27.domain.review.Avis;
import java.time.Instant;

/** Avis vu par l'ADMIN pour la moderation : texte, mission et artisan, sans le client. */
public record AvisAdminReponse(
    Long id,
    Long missionId,
    Long profilArtisanId,
    int note,
    String commentaire,
    Instant creeLe,
    boolean masque) {

  public static AvisAdminReponse depuis(Avis avis) {
    return new AvisAdminReponse(
        avis.getId(),
        avis.getMissionId(),
        avis.getProfilArtisanId(),
        avis.getNote(),
        avis.getCommentaire(),
        avis.getCreeLe(),
        !avis.estVisible());
  }
}
