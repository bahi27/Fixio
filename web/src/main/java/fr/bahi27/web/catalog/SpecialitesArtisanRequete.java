package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.SpecialiteArtisanCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

/** Liste complete des specialites du profil : elle remplace la precedente. */
public record SpecialitesArtisanRequete(@NotNull @Valid List<SpecialiteRequete> specialites) {

  public List<SpecialiteArtisanCommand> versCommandes() {
    return specialites.stream().map(SpecialiteRequete::versCommande).toList();
  }

  /** Une specialite proposee, avec son tarif indicatif en centimes et l'experience declaree. */
  public record SpecialiteRequete(
      @NotNull(message = "La specialite est obligatoire") Long specialiteId,
      @NotNull(message = "Le tarif indicatif est obligatoire")
          @Positive(message = "Le tarif indicatif doit etre superieur a zero")
          Long tarifHoraireIndicatifCentimes,
      @NotNull(message = "Les annees d'experience sont obligatoires")
          @PositiveOrZero(message = "Les annees d'experience ne peuvent pas etre negatives")
          Integer anneesExperience,
      String precisionMetier) {

    public SpecialiteArtisanCommand versCommande() {
      return new SpecialiteArtisanCommand(
          specialiteId, tarifHoraireIndicatifCentimes, anneesExperience, precisionMetier);
    }
  }
}
