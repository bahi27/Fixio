package fr.bahi27.web.mission;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Motif obligatoire d'une annulation par l'ADMIN, lu par le client et l'artisan. */
public record AnnulationMissionRequete(
    @NotBlank(message = "Le motif est obligatoire")
        @Size(min = 5, max = 500, message = "Le motif fait de 5 a 500 caracteres")
        String motif) {}
