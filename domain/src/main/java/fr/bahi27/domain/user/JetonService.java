package fr.bahi27.domain.user;

/** Port de fabrication des jetons d'authentification, implemente hors du domaine. */
public interface JetonService {

  /** Genere un jeton opaque, jamais stocke en clair. */
  String generer();

  /** Empreinte stockee en base, seule valeur comparable. */
  String empreinte(String jeton);

  /**
   * Jeton CSRF lie a une session : toujours le meme pour un jeton donne, impossible a deviner sans
   * lui, et ne permettant pas de le retrouver.
   */
  String jetonCsrf(String jeton);
}
