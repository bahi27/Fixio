package fr.bahi27.web.user;

/** Jeton a presenter ensuite dans l'entete Authorization: Bearer. */
public record ConnexionReponse(String jeton, UtilisateurReponse utilisateur) {}
