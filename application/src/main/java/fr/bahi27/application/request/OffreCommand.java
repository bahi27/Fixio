package fr.bahi27.application.request;

import java.time.Instant;

/** Contenu d'une offre saisi par l'artisan. Prix en centimes. */
public record OffreCommand(
    Long prixProposeCentimes,
    String description,
    Double dureeEstimeeHeures,
    Instant dateExpiration) {}
