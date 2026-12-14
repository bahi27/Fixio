package fr.bahi27.web.notification;

import jakarta.validation.constraints.NotNull;

/** Les trois choix sont obligatoires. */
public record PreferencesRequete(
    @NotNull(message = "Choix des emails d'offres obligatoire") Boolean offres,
    @NotNull(message = "Choix des emails de messages obligatoire") Boolean messages,
    @NotNull(message = "Choix des emails de missions obligatoire") Boolean missions) {}
