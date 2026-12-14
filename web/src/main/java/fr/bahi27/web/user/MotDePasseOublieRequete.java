package fr.bahi27.web.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Demande d'un lien de reinitialisation du mot de passe. */
public record MotDePasseOublieRequete(
    @NotBlank(message = "L'email est obligatoire")
        @Size(max = 254, message = "L'email est trop long")
        String email) {}
