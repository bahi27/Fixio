package fr.bahi27.application.catalog;

/** Artisan d'une mission : son nom public et le compte a joindre, ni SIRET ni identite legale. */
public record ArtisanRetenu(Long utilisateurId, String nomAffichage) {}
