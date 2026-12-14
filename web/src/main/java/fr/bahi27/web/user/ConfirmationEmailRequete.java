package fr.bahi27.web.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Jeton du lien de confirmation recu par email. */
public record ConfirmationEmailRequete(
    @NotBlank(message = "Le lien est incomplet") @Size(max = 200, message = "Le lien est invalide")
        String jeton) {}
