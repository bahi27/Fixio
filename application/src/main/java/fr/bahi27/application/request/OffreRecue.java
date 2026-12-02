package fr.bahi27.application.request;

import fr.bahi27.application.catalog.ArtisanPublic;
import fr.bahi27.domain.request.Offre;

/** Offre montree au client, avec les seuls champs publics de son auteur. */
public record OffreRecue(Offre offre, ArtisanPublic artisan) {}
