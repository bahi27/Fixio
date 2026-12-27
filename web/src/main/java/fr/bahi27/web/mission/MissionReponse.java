package fr.bahi27.web.mission;

import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.StatutMission;
import java.time.Instant;

/**
 * Resume d'une mission, identique pour ses deux participants et pour l'ADMIN : ni rue, ni
 * coordonnees. Le motif d'annulation n'existe que si l'ADMIN a annule la mission. Paiement direct :
 * ce que le client (envoye) et l'artisan (recu) ont declare, ou null.
 */
public record MissionReponse(
    Long id,
    Long offreId,
    StatutMission statut,
    Long prixFinalCentimes,
    String ville,
    Instant datePlanifiee,
    Instant dateDebut,
    Instant dateFin,
    Instant creeLe,
    String motifAnnulation,
    Instant paiementEnvoyeLe,
    Instant paiementRecuLe) {

  public static MissionReponse depuis(Mission mission) {
    return new MissionReponse(
        mission.getId(),
        mission.getOffreId(),
        mission.getStatut(),
        mission.getPrixFinalCentimes(),
        mission.getAdresse().ville(),
        mission.getDatePlanifiee(),
        mission.getDateDebut(),
        mission.getDateFin(),
        mission.getCreeLe(),
        mission.getMotifAnnulation(),
        mission.getPaiementEnvoyeLe(),
        mission.getPaiementRecuLe());
  }
}
