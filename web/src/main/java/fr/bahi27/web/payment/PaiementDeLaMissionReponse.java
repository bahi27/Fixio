package fr.bahi27.web.payment;

import fr.bahi27.application.payment.SuiviPaiement;

/**
 * Le paiement d'une mission, vu par son client ou son artisan. {@code enLigne} dit si le site
 * propose de payer ; {@code paiement} est null tant que le client n'a pas commence a payer ; {@code
 * versement} est le statut du versement a l'artisan, null tant que les fonds ne sont pas liberes ;
 * {@code compteArtisanActif} dit si l'artisan peut deja recevoir des fonds. Ni commission, ni
 * identifiant de compte, ni reference du prestataire.
 */
public record PaiementDeLaMissionReponse(
    boolean enLigne, PaiementReponse paiement, String versement, boolean compteArtisanActif) {

  public static PaiementDeLaMissionReponse depuis(boolean enLigne, SuiviPaiement suivi) {
    return new PaiementDeLaMissionReponse(
        enLigne,
        suivi.paiement() == null ? null : PaiementReponse.depuis(suivi.paiement()),
        suivi.versement() == null ? null : suivi.versement().name(),
        suivi.compteArtisanActif());
  }
}
