package fr.bahi27.web.mission;

import fr.bahi27.application.mission.MissionPourClient;
import fr.bahi27.domain.catalog.MoyenPaiement;
import java.util.Set;

/**
 * Detail vu par le client : jamais l'email, le SIRET ni le nom legal de l'artisan. Les moyens de
 * paiement disent comment payer l'artisan, directement.
 */
public record MissionClientDetailReponse(
    MissionReponse mission,
    Long demandeId,
    String titreDemande,
    AdresseMissionReponse adresse,
    String artisanNomAffichage,
    String artisanTelephone,
    Set<MoyenPaiement> moyensPaiement) {

  public static MissionClientDetailReponse depuis(MissionPourClient detail) {
    return new MissionClientDetailReponse(
        MissionReponse.depuis(detail.mission()),
        detail.demandeId(),
        detail.titreDemande(),
        AdresseMissionReponse.depuis(detail.mission()),
        detail.artisanNomAffichage(),
        detail.artisanTelephone(),
        detail.moyensPaiement());
  }
}
