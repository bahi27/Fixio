package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.CreationProfilCommand;
import fr.bahi27.domain.catalog.ProfilArtisan;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corps de la requete de creation du profil artisan. */
public record CreationProfilArtisanRequete(
    @NotBlank(message = "Le nom d'affichage est obligatoire")
        @Size(
            min = ProfilArtisan.LONGUEUR_MIN_NOM_AFFICHAGE,
            max = ProfilArtisan.LONGUEUR_MAX_NOM_AFFICHAGE)
        String nomAffichage,
    @NotBlank(message = "Le numero SIRET est obligatoire") @Size(max = 20) String numeroSiret,
    @NotBlank(message = "La ville d'intervention est obligatoire") @Size(max = 100)
        String villeIntervention,
    @Size(max = 2000, message = "La description ne doit pas depasser 2000 caracteres")
        String description) {

  public CreationProfilCommand versCommande() {
    return new CreationProfilCommand(nomAffichage, numeroSiret, villeIntervention, description);
  }
}
