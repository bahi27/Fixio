package fr.bahi27.web.user;

import jakarta.validation.constraints.NotBlank;

/** Corps de la requete de connexion. */
public record ConnexionRequete(
    @NotBlank(message = "L'email est obligatoire") String email,
    @NotBlank(message = "Le mot de passe est obligatoire") String motDePasse) {}
