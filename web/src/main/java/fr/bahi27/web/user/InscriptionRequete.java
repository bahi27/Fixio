package fr.bahi27.web.user;

import fr.bahi27.application.user.InscriptionCommand;
import fr.bahi27.domain.user.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corps de la requete d'inscription. */
public record InscriptionRequete(
    @NotBlank(message = "L'email est obligatoire") @Email(message = "L'email n'est pas valide")
        String email,
    @NotBlank(message = "Le mot de passe est obligatoire") String motDePasse,
    @NotBlank(message = "Le nom est obligatoire") @Size(max = 100) String nom,
    @NotBlank(message = "Le prenom est obligatoire") @Size(max = 100) String prenom,
    @Size(max = 20, message = "Le telephone ne doit pas depasser 20 caracteres") String telephone,
    @NotNull(message = "Le role est obligatoire") Role role) {

  public InscriptionCommand versCommande() {
    return new InscriptionCommand(email, motDePasse, nom, prenom, telephone, role);
  }
}
