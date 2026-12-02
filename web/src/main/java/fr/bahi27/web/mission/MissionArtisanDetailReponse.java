package fr.bahi27.web.mission;

import fr.bahi27.application.mission.MissionPourArtisan;

/** Detail vu par l'artisan : jamais l'email ni le nom du client. */
public record MissionArtisanDetailReponse(
    MissionReponse mission,
    Long demandeId,
    String titreDemande,
    AdresseMissionReponse adresse,
    String clientPrenom,
    String clientTelephone) {

  public static MissionArtisanDetailReponse depuis(MissionPourArtisan detail) {
    return new MissionArtisanDetailReponse(
        MissionReponse.depuis(detail.mission()),
        detail.demandeId(),
        detail.titreDemande(),
        AdresseMissionReponse.depuis(detail.mission()),
        detail.clientPrenom(),
        detail.clientTelephone());
  }
}
