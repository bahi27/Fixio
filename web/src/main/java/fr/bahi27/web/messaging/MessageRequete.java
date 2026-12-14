package fr.bahi27.web.messaging;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Texte seul, 1000 caracteres au plus, sans telephone ni email. */
public record MessageRequete(
    @NotBlank(message = "Le message est vide")
        @Size(max = 1000, message = "Un message fait 1000 caracteres au plus")
        String contenu) {}
