package fr.bahi27.application.catalog;

/** Une specialite proposee par l'artisan, avec son tarif et son experience. */
public record SpecialiteArtisanCommand(
    Long specialiteId, Long tarifHoraireIndicatifCentimes, int anneesExperience) {}
