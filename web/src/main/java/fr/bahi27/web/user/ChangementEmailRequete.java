package fr.bahi27.web.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Nouvelle adresse e-mail : le mot de passe actuel est exige. */
public record ChangementEmailRequete(@NotBlank @Email String email, @NotBlank String motDePasse) {}
