package fr.bahi27.application.catalog;

import java.util.List;
import java.util.Set;

/**
 * Ce que les autres modules ont besoin de savoir d'un artisan : ni SIRET, ni identite.
 *
 * @param profilId identifiant du profil artisan, null si l'utilisateur n'en a pas encore
 * @param verifie profil au statut VERIFIE
 * @param specialiteIds metiers dont il voit les demandes ; vide s'il n'en a choisi aucun
 * @param codesPostauxTropLoin a plus de 100 km de sa ville : il n'en voit pas les demandes
 * @param accepteUnPaiement au moins un moyen de paiement choisi : exige pour proposer une offre
 */
public record HabilitationArtisan(
    Long profilId,
    boolean verifie,
    List<Long> specialiteIds,
    Set<String> codesPostauxTropLoin,
    boolean accepteUnPaiement) {

  public HabilitationArtisan {
    specialiteIds = List.copyOf(specialiteIds);
    codesPostauxTropLoin = Set.copyOf(codesPostauxTropLoin);
  }

  static HabilitationArtisan sansProfil() {
    return new HabilitationArtisan(null, false, List.of(), Set.of(), false);
  }
}
