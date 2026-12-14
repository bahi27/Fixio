package fr.bahi27.web.payment;

/** Page du prestataire ou envoyer le client ; {@code payee} : simulation de developpement. */
public record SessionPaiementReponse(String url, boolean payee) {}
