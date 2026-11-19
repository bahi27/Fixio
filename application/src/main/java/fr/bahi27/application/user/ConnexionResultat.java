package fr.bahi27.application.user;

import fr.bahi27.domain.user.Utilisateur;

/** Resultat d'une connexion reussie : le jeton en clair n'est affiche qu'une seule fois. */
public record ConnexionResultat(String jeton, Utilisateur utilisateur) {}
