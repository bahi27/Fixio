package fr.bahi27.application.catalog;

/**
 * Une specialite proposee par l'artisan, avec son tarif, son experience et, pour Autre, son metier.
 */
public record SpecialiteArtisanCommand(
    Long specialiteId,
    Long tarifHoraireIndicatifCentimes,
    int anneesExperience,
    String precisionMetier) {}
