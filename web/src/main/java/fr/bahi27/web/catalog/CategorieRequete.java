package fr.bahi27.web.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corps de la requete de creation ou de modification d'une categorie. */
public record CategorieRequete(
    @NotBlank(message = "Le nom de la categorie est obligatoire") @Size(max = 100) String nom,
    @Size(max = 2000, message = "La description ne doit pas depasser 2000 caracteres")
        String description) {}
