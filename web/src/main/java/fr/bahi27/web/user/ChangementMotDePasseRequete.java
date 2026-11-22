package fr.bahi27.web.user;

import jakarta.validation.constraints.NotBlank;

/** Changement de mot de passe : l'ancien est obligatoire. */
public record ChangementMotDePasseRequete(
    @NotBlank String ancienMotDePasse, @NotBlank String nouveauMotDePasse) {}
