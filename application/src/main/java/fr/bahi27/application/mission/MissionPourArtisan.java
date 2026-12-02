package fr.bahi27.application.mission;

import fr.bahi27.domain.mission.Mission;

/**
 * Detail d'une mission vu par son artisan. Prenom et telephone du client sont null des que la
 * mission est terminee ou annulee.
 */
public record MissionPourArtisan(
    Mission mission,
    Long demandeId,
    String titreDemande,
    String clientPrenom,
    String clientTelephone) {}
