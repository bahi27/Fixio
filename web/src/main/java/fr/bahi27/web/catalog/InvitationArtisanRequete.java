package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.InvitationCommand;
import fr.bahi27.domain.catalog.ProfilArtisan;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Fiche d'un artisan a inviter, remplie par l'administrateur. */
public record InvitationArtisanRequete(
    @NotBlank(message = "Le numero SIRET est obligatoire") @Size(max = 20) String numeroSiret,
    @NotBlank(message = "Le telephone est obligatoire") @Size(max = 20) String telephone,
    @NotBlank(message = "Le nom d'affichage est obligatoire")
        @Size(
            min = ProfilArtisan.LONGUEUR_MIN_NOM_AFFICHAGE,
            max = ProfilArtisan.LONGUEUR_MAX_NOM_AFFICHAGE)
        String nomAffichage,
    @NotBlank(message = "La ville d'intervention est obligatoire") @Size(max = 100)
        String villeIntervention,
    @NotNull(message = "Le metier est obligatoire") Long specialiteId) {

  public InvitationCommand versCommande() {
    return new InvitationCommand(
        numeroSiret, telephone, nomAffichage, villeIntervention, specialiteId);
  }
}
