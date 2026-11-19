package fr.bahi27.application.user;

import fr.bahi27.domain.user.Role;

/** Donnees saisies par un visiteur pour creer un compte. */
public record InscriptionCommand(
    String email, String motDePasse, String nom, String prenom, String telephone, Role role) {}
