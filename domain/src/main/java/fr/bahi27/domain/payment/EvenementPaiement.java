package fr.bahi27.domain.payment;

/**
 * Evenement signe recu du prestataire. {@code paiementId} est notre identifiant, renvoye par le
 * prestataire dans les metadonnees ; {@code paiementExterne} est sa reference du paiement.
 */
public record EvenementPaiement(
    String id, TypeEvenementPaiement type, Long paiementId, String paiementExterne) {}
