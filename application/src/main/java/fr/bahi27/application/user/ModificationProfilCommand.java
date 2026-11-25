package fr.bahi27.application.user;

/** Donnees modifiables par l'utilisateur lui-meme sur son profil. */
public record ModificationProfilCommand(
    String email, String nom, String prenom, String telephone) {}
