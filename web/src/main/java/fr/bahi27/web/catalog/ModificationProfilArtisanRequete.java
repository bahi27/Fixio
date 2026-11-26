package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.ModificationProfilCommand;
import fr.bahi27.domain.catalog.ProfilArtisan;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corps de la requete de modification du profil artisan. */
public record ModificationProfilArtisanRequete(
    @NotBlank(message = "Le nom d'affichage est obligatoire")
        @Size(
            min = ProfilArtisan.LONGUEUR_MIN_NOM_AFFICHAGE,
            max = ProfilArtisan.LONGUEUR_MAX_NOM_AFFICHAGE)
        String nomAffichage,
    @NotBlank(message = "La ville d'intervention est obligatoire") @Size(max = 100)
        String villeIntervention,
    @Size(max = 2000, message = "La description ne doit pas depasser 2000 caracteres")
        String description,
    boolean disponible) {

  public ModificationProfilCommand versCommande() {
    return new ModificationProfilCommand(nomAffichage, villeIntervention, description, disponible);
  }
}
