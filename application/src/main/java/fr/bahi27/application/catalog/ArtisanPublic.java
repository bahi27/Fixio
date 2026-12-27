package fr.bahi27.application.catalog;

import fr.bahi27.domain.catalog.MoyenPaiement;
import java.util.Set;

/**
 * Champs publics d'un artisan montres a un client : jamais SIRET, email, telephone ni nom legal.
 *
 * @param tarifHoraireIndicatifCentimes tarif pour la specialite demandee, null si l'artisan ne la
 *     propose plus
 */
public record ArtisanPublic(
    Long profilId,
    String nomAffichage,
    double noteMoyenne,
    int nombreAvis,
    Long tarifHoraireIndicatifCentimes,
    String villeIntervention,
    Set<MoyenPaiement> moyensPaiement) {}
