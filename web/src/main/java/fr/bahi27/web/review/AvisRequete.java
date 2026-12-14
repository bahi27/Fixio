package fr.bahi27.web.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Note de 1 a 5 et commentaire facultatif, 500 caracteres au plus. */
public record AvisRequete(
    @NotNull(message = "La note est obligatoire")
        @Min(value = 1, message = "La note va de 1 a 5")
        @Max(value = 5, message = "La note va de 1 a 5")
        Integer note,
    @Size(max = 500, message = "Le commentaire fait 500 caracteres au plus") String commentaire) {}
