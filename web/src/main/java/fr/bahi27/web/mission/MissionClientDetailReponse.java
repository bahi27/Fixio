package fr.bahi27.web.mission;

import fr.bahi27.application.mission.MissionPourClient;

/** Detail vu par le client : jamais l'email, le SIRET ni le nom legal de l'artisan. */
public record MissionClientDetailReponse(
    MissionReponse mission,
    Long demandeId,
    String titreDemande,
    AdresseMissionReponse adresse,
    String artisanNomAffichage,
    String artisanTelephone) {

  public static MissionClientDetailReponse depuis(MissionPourClient detail) {
    return new MissionClientDetailReponse(
        MissionReponse.depuis(detail.mission()),
        detail.demandeId(),
        detail.titreDemande(),
        AdresseMissionReponse.depuis(detail.mission()),
        detail.artisanNomAffichage(),
        detail.artisanTelephone());
  }
}
