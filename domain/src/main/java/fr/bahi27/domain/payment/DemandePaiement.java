package fr.bahi27.domain.payment;

/** Ce que le prestataire doit encaisser, et ou renvoyer le client ensuite. */
public record DemandePaiement(
    Long paiementId, long montantCentimes, String libelle, String urlRetour, String urlAbandon) {}
