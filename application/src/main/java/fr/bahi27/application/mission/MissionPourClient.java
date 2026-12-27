package fr.bahi27.application.mission;

import fr.bahi27.domain.catalog.MoyenPaiement;
import fr.bahi27.domain.mission.Mission;
import java.util.Set;

/**
 * Detail d'une mission vu par son client.
 *
 * @param moyensPaiement ce que l'artisan accepte : le client le paie directement
 * @param artisanTelephone null si la mission est finie ou si l'artisan n'en a pas renseigne
 */
public record MissionPourClient(
    Mission mission,
    Long demandeId,
    String titreDemande,
    String artisanNomAffichage,
    String artisanTelephone,
    Set<MoyenPaiement> moyensPaiement) {}
