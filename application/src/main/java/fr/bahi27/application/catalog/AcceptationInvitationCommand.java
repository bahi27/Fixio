package fr.bahi27.application.catalog;

/** Ce que l'artisan ajoute a la fiche preparee par l'administrateur. */
public record AcceptationInvitationCommand(
    String email,
    String motDePasse,
    String nom,
    String prenom,
    Long tarifHoraireIndicatifCentimes,
    int anneesExperience) {}
