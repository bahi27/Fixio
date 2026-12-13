package fr.bahi27.web.user;

/** Session du site : le jeton voyage seulement dans le cookie, jamais dans le corps. */
public record SessionReponse(UtilisateurReponse utilisateur) {}
