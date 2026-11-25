package fr.bahi27.application.catalog;

/** Donnees fournies par un artisan qui cree son profil. */
public record CreationProfilCommand(
    String nomAffichage, String numeroSiret, String villeIntervention, String description) {}
