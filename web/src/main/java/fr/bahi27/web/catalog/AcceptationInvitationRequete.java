package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.AcceptationInvitationCommand;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Ce que l'artisan ajoute a la fiche preparee : son compte et son tarif. */
public record AcceptationInvitationRequete(
    @NotBlank(message = "Le lien est incomplet") @Size(max = 200, message = "Le lien est invalide")
        String jeton,
    @NotBlank(message = "L'email est obligatoire") @Email(message = "L'email n'est pas valide")
        String email,
    @NotBlank(message = "Le mot de passe est obligatoire") String motDePasse,
    @NotBlank(message = "Le nom est obligatoire") @Size(max = 100) String nom,
    @NotBlank(message = "Le prenom est obligatoire") @Size(max = 100) String prenom,
    @NotNull(message = "Le tarif indicatif est obligatoire")
        @Positive(message = "Le tarif indicatif doit etre superieur a zero")
        Long tarifHoraireIndicatifCentimes,
    @NotNull(message = "Les annees d'experience sont obligatoires")
        @PositiveOrZero(message = "Les annees d'experience ne peuvent pas etre negatives")
        Integer anneesExperience) {

  public AcceptationInvitationCommand versCommande() {
    return new AcceptationInvitationCommand(
        email, motDePasse, nom, prenom, tarifHoraireIndicatifCentimes, anneesExperience);
  }
}
