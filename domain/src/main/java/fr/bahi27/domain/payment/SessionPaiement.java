package fr.bahi27.domain.payment;

/**
 * Session de paiement ouverte chez le prestataire : la page ou envoyer le client. {@code payee} est
 * vrai seulement pour la simulation de developpement, qui accepte le paiement sans redirection.
 */
public record SessionPaiement(String id, String url, boolean payee) {}
