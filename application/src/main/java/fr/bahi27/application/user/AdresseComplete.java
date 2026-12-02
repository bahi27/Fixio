package fr.bahi27.application.user;

/** Adresse entiere d'un client, reservee a la copie dans une mission. */
public record AdresseComplete(String rue, String codePostal, String ville, String pays) {}
