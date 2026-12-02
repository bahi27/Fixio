package fr.bahi27.application.user;

/**
 * De quoi joindre l'autre participant d'une mission : jamais l'email ni le nom.
 *
 * @param telephone null si l'utilisateur ne l'a pas renseigne
 */
public record ContactUtilisateur(String prenom, String telephone) {}
