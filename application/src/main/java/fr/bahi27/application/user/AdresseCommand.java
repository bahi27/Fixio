package fr.bahi27.application.user;

/** Donnees d'une adresse saisie par l'utilisateur. */
public record AdresseCommand(
    String rue, String codePostal, String ville, String pays, boolean parDefaut) {}
