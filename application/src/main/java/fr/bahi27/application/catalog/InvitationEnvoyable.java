package fr.bahi27.application.catalog;

import fr.bahi27.domain.catalog.ResultatAnnuaire;

/** Lien a envoyer a l'artisan : montre une seule fois, il n'est garde nulle part en clair. */
public record InvitationEnvoyable(String lien, ResultatAnnuaire resultatAnnuaire) {}
