package fr.bahi27.application.request;

/**
 * Ce que le module mission a besoin de savoir d'une offre acceptee.
 *
 * @param clientId identifiant de l'utilisateur client
 * @param artisanId identifiant du profil artisan retenu
 */
public record Attribution(
    Long offreId, Long demandeId, Long clientId, Long artisanId, String titreDemande) {}
