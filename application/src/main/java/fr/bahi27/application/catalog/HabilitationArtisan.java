package fr.bahi27.application.catalog;

import java.util.List;

/**
 * Ce que les autres modules ont besoin de savoir d'un artisan : ni SIRET, ni identite.
 *
 * @param profilId identifiant du profil artisan, null si l'utilisateur n'en a pas encore
 * @param verifie profil au statut VERIFIE
 * @param specialiteIds specialites declarees dans le profil
 * @param accepteUnPaiement au moins un moyen de paiement choisi : exige pour proposer une offre
 */
public record HabilitationArtisan(
    Long profilId, boolean verifie, List<Long> specialiteIds, boolean accepteUnPaiement) {

  public HabilitationArtisan {
    specialiteIds = List.copyOf(specialiteIds);
  }

  static HabilitationArtisan sansProfil() {
    return new HabilitationArtisan(null, false, List.of(), false);
  }
}
