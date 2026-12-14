package fr.bahi27.web.request;

import jakarta.validation.constraints.Size;

/** Motif facultatif d'un masquage, conserve dans le journal d'audit seulement. */
public record MasquageRequete(
    @Size(max = 500, message = "Le motif ne peut pas depasser 500 caracteres") String motif) {}
