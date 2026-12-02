package fr.bahi27.application.mission;

import fr.bahi27.domain.mission.Mission;

/**
 * Detail d'une mission vu par son client.
 *
 * @param artisanTelephone null si la mission est finie ou si l'artisan n'en a pas renseigne
 */
public record MissionPourClient(
    Mission mission,
    Long demandeId,
    String titreDemande,
    String artisanNomAffichage,
    String artisanTelephone) {}
