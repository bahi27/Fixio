package fr.bahi27.web.payment;

/** Le paiement d'une mission, ou null ; {@code enLigne} dit si le site propose de payer. */
public record PaiementDeLaMissionReponse(boolean enLigne, PaiementReponse paiement) {}
