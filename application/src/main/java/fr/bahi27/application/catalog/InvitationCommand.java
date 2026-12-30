package fr.bahi27.application.catalog;

/** Ce que l'administrateur sait de l'artisan qu'il invite. */
public record InvitationCommand(
    String numeroSiret,
    String telephone,
    String nomAffichage,
    String villeIntervention,
    Long specialiteId) {}
