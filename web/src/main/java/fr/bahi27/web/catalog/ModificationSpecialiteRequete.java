package fr.bahi27.web.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corps de la requete de modification d'une specialite ; sa categorie ne change pas. */
public record ModificationSpecialiteRequete(
    @NotBlank(message = "Le nom de la specialite est obligatoire") @Size(max = 100) String nom,
    @Size(max = 2000, message = "La description ne doit pas depasser 2000 caracteres")
        String description) {}
