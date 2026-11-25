package fr.bahi27.web.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corps de la requete de changement de SIRET : le profil repasse en attente s'il etait verifie. */
public record ChangementSiretRequete(
    @NotBlank(message = "Le numero SIRET est obligatoire") @Size(max = 20) String numeroSiret) {}
