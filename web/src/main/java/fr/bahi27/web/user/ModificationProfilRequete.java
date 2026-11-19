package fr.bahi27.web.user;

import fr.bahi27.application.user.ModificationProfilCommand;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corps de la requete de modification de profil. */
public record ModificationProfilRequete(
    @NotBlank(message = "L'email est obligatoire") @Email(message = "L'email n'est pas valide")
        String email,
    @NotBlank(message = "Le nom est obligatoire") @Size(max = 100) String nom,
    @NotBlank(message = "Le prenom est obligatoire") @Size(max = 100) String prenom,
    @Size(max = 20, message = "Le telephone ne doit pas depasser 20 caracteres") String telephone) {

  public ModificationProfilCommand versCommande() {
    return new ModificationProfilCommand(email, nom, prenom, telephone);
  }
}
