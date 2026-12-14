package fr.bahi27.web.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Nouveau mot de passe choisi avec le jeton recu par email. */
public record ReinitialisationRequete(
    @NotBlank(message = "Le lien est incomplet") @Size(max = 200, message = "Le lien est invalide")
        String jeton,
    @NotBlank(message = "Le mot de passe est obligatoire") String motDePasse) {}
