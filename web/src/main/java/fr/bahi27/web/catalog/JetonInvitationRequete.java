package fr.bahi27.web.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Jeton du lien : dans le corps et non dans l'adresse, pour ne jamais finir dans un journal. */
public record JetonInvitationRequete(
    @NotBlank(message = "Le lien est incomplet") @Size(max = 200, message = "Le lien est invalide")
        String jeton) {}
