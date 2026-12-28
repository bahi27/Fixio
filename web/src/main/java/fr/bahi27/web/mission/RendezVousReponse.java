package fr.bahi27.web.mission;

import fr.bahi27.application.mission.RendezVous;
import java.time.Instant;

/**
 * Une intervention planifiee : titre et ville, jamais l'adresse ni le telephone.
 *
 * @param datePlanifiee null si l'artisan ne l'a pas encore fixee
 */
public record RendezVousReponse(
    Long missionId,
    Instant datePlanifiee,
    String titreDemande,
    String ville,
    String artisanNomAffichage) {

  public static RendezVousReponse depuis(RendezVous rendezVous) {
    return new RendezVousReponse(
        rendezVous.mission().getId(),
        rendezVous.mission().getDatePlanifiee(),
        rendezVous.titreDemande(),
        rendezVous.ville(),
        rendezVous.artisan() == null ? null : rendezVous.artisan().getNomAffichage());
  }
}
