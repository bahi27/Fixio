package fr.bahi27.domain.payment;

/**
 * Transfert a faire vers le compte de l'artisan. {@code paiementExterne} est la reference du
 * paiement du client : le transfert cite sa charge d'origine.
 */
public record DemandeTransfert(
    Long transfertId,
    Long missionId,
    String compteExterne,
    String paiementExterne,
    long montantCentimes) {}
