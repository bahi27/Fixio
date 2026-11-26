package fr.bahi27.application.catalog;

/** Partie modifiable du profil artisan ; le SIRET a sa propre operation. */
public record ModificationProfilCommand(
    String nomAffichage, String villeIntervention, String description, boolean disponible) {}
