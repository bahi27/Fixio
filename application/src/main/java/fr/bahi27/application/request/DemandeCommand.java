package fr.bahi27.application.request;

import fr.bahi27.domain.request.NiveauUrgence;
import java.time.Instant;

/** Contenu d'une demande saisi par le client, a la creation comme a la modification. */
public record DemandeCommand(
    Long specialiteId,
    Long adresseId,
    String titre,
    String description,
    Long budgetMinCentimes,
    Long budgetMaxCentimes,
    NiveauUrgence urgence,
    Instant dateInterventionSouhaitee,
    String precisionMetier) {}
