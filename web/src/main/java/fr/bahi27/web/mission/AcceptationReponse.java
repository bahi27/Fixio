package fr.bahi27.web.mission;

import fr.bahi27.application.mission.MissionCreee;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.request.StatutOffre;

/** Resultat d'une acceptation : offre ACCEPTEE, demande ATTRIBUEE et mission PLANIFIEE. */
public record AcceptationReponse(
    Long offreId,
    Long demandeId,
    Long prixCentimes,
    StatutOffre statutOffre,
    StatutDemande statutDemande,
    Long missionId,
    StatutMission statutMission) {

  public static AcceptationReponse depuis(MissionCreee creee) {
    return new AcceptationReponse(
        creee.offre().offreId(),
        creee.offre().demandeId(),
        creee.offre().prixCentimes(),
        StatutOffre.ACCEPTEE,
        StatutDemande.ATTRIBUEE,
        creee.mission().getId(),
        creee.mission().getStatut());
  }
}
