package fr.bahi27.web.mission;

import fr.bahi27.application.mission.MissionPourClient;
import fr.bahi27.domain.catalog.MoyenPaiement;
import fr.bahi27.web.common.AdressePhoto;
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
    Set<MoyenPaiement> moyensPaiement,
    String artisanPhoto) {

  public static MissionClientDetailReponse depuis(MissionPourClient detail, String versionPhoto) {
    return new MissionClientDetailReponse(
        MissionReponse.depuis(detail.mission()),
        detail.demandeId(),
        detail.titreDemande(),
        AdresseMissionReponse.depuis(detail.mission()),
        detail.artisanNomAffichage(),
        detail.artisanTelephone(),
        detail.moyensPaiement(),
        AdressePhoto.artisanDeLOffre(
            detail.demandeId(), detail.mission().getOffreId(), versionPhoto));
  }
}
