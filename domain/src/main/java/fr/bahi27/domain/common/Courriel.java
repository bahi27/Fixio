package fr.bahi27.domain.common;

/**
 * Envoi de courriels. Un adaptateur ne leve jamais d'exception vers l'appelant : un echec d'envoi
 * est journalise et n'annule pas l'action de l'utilisateur.
 */
@FunctionalInterface
public interface Courriel {

  void envoyer(MessageCourriel message);
}
