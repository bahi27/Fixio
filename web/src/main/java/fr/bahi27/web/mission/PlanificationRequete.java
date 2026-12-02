package fr.bahi27.web.mission;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** Date d'intervention fixee ou deplacee par l'artisan ; le domaine exige une date future. */
public record PlanificationRequete(
    @NotNull(message = "La date d'intervention est obligatoire") Instant datePlanifiee) {}
