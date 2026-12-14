package fr.bahi27.domain.payment;

/** Criteres du tableau de bord ; null veut dire « tous ». */
public record FiltrePaiements(StatutPaiement statut, Boolean litige) {}
