package fr.bahi27.web.catalog;

import fr.bahi27.domain.catalog.StatutVerification;
import jakarta.validation.constraints.NotNull;

/** Statut cible choisi par l'administrateur : VERIFIE ou REFUSE. */
public record VerificationArtisanRequete(
    @NotNull(message = "Le statut cible est obligatoire") StatutVerification statut) {}
