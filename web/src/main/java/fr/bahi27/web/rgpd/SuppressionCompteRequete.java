package fr.bahi27.web.rgpd;

import jakarta.validation.constraints.NotBlank;

/** Le mot de passe est redemande : la suppression est definitive. */
public record SuppressionCompteRequete(
    @NotBlank(message = "Le mot de passe est obligatoire") String motDePasse) {}
