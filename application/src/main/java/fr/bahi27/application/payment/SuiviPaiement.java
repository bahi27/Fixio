package fr.bahi27.application.payment;

import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.StatutTransfert;

/**
 * Paiement d'une mission vu par ses participants : le paiement (nul tant que le client n'a pas
 * commence a payer), le versement a l'artisan (nul tant que les fonds ne sont pas liberes) et si
 * l'artisan peut deja recevoir des fonds.
 */
public record SuiviPaiement(
    PaiementMission paiement, StatutTransfert versement, boolean compteArtisanActif) {}
