package fr.bahi27.web.user;

import jakarta.validation.constraints.Size;

/** Motif facultatif d'une suspension, conserve dans le journal d'audit seulement. */
public record SuspensionRequete(
    @Size(max = 500, message = "Le motif ne peut pas depasser 500 caracteres") String motif) {}
