package fr.bahi27.web.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corps de la requete de creation d'une specialite. */
public record CreationSpecialiteRequete(
    @NotNull(message = "La categorie est obligatoire") Long categorieId,
    @NotBlank(message = "Le nom de la specialite est obligatoire") @Size(max = 100) String nom,
    @Size(max = 2000, message = "La description ne doit pas depasser 2000 caracteres")
        String description) {}
