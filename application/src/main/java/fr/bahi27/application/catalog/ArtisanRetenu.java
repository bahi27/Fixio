package fr.bahi27.application.catalog;

import fr.bahi27.domain.catalog.MoyenPaiement;
import java.util.Set;

/**
 * Artisan d'une mission : son nom public, le compte a joindre et les moyens de paiement qu'il
 * accepte. Ni SIRET ni identite legale.
 */
public record ArtisanRetenu(
    Long utilisateurId, String nomAffichage, Set<MoyenPaiement> moyensPaiement) {}
