package fr.bahi27.web.common;

import fr.bahi27.domain.user.Utilisateur;
import jakarta.servlet.http.HttpServletRequest;

/** Recupere l'utilisateur que la couche de securite a depose dans la requete. */
public final class UtilisateurCourant {

  public static final String ATTRIBUT_UTILISATEUR = "utilisateurAuthentifie";

  public static final String ATTRIBUT_JETON = "jetonAuthentifie";

  private UtilisateurCourant() {}

  public static Utilisateur depuis(HttpServletRequest requete) {
    Object valeur = requete.getAttribute(ATTRIBUT_UTILISATEUR);
    if (!(valeur instanceof Utilisateur utilisateur)) {
      throw new IllegalStateException("Aucun utilisateur authentifie sur cette requete");
    }
    return utilisateur;
  }

  /** Jeton brut presente par le client, utile uniquement pour le revoquer. */
  public static String jeton(HttpServletRequest requete) {
    Object valeur = requete.getAttribute(ATTRIBUT_JETON);
    if (!(valeur instanceof String jeton)) {
      throw new IllegalStateException("Aucun jeton authentifie sur cette requete");
    }
    return jeton;
  }
}
