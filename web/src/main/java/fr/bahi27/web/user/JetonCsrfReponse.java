package fr.bahi27.web.user;

/** Valeur a renvoyer dans l'en-tete X-CSRF-Token de chaque modification. */
public record JetonCsrfReponse(String jetonCsrf) {}
