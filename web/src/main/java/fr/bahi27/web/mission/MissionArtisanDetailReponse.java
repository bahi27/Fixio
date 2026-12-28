package fr.bahi27.web.mission;

import fr.bahi27.application.mission.MissionPourArtisan;
import fr.bahi27.web.common.AdressePhoto;

/** Detail vu par l'artisan : jamais l'email ni le nom du client. */
public record MissionArtisanDetailReponse(
    MissionReponse mission,
    Long demandeId,
    String titreDemande,
    AdresseMissionReponse adresse,
    String clientPrenom,
    String clientTelephone,
    String clientPhoto) {

  public static MissionArtisanDetailReponse depuis(MissionPourArtisan detail, String versionPhoto) {
    return new MissionArtisanDetailReponse(
        MissionReponse.depuis(detail.mission()),
        detail.demandeId(),
        detail.titreDemande(),
        AdresseMissionReponse.depuis(detail.mission()),
        detail.clientPrenom(),
        detail.clientTelephone(),
        AdressePhoto.clientDeLaMission(detail.mission().getId(), versionPhoto));
  }
}
