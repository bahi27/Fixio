package fr.bahi27.web.catalog;

import fr.bahi27.domain.catalog.StatutVerification;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Statut cible choisi par l'administrateur : VERIFIE, ou REFUSE avec un motif lu par l'artisan. */
public record VerificationArtisanRequete(
    @NotNull(message = "Le statut cible est obligatoire") StatutVerification statut,
    @Size(max = 500, message = "Le motif ne peut pas depasser 500 caracteres") String motif) {

  public VerificationArtisanRequete(StatutVerification statut) {
    this(statut, null);
  }
}
