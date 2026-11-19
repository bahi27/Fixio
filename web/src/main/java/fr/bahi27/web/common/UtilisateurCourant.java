package fr.bahi27.web.common;

import fr.bahi27.domain.user.Utilisateur;
import jakarta.servlet.http.HttpServletRequest;

/** Recupere l'utilisateur que le filtre d'authentification a depose dans la requete. */
public final class UtilisateurCourant {

  private UtilisateurCourant() {}

  public static Utilisateur depuis(HttpServletRequest requete) {
    Object valeur = requete.getAttribute(AuthentificationFilter.ATTRIBUT_UTILISATEUR);
    if (!(valeur instanceof Utilisateur utilisateur)) {
      throw new IllegalStateException("Aucun utilisateur authentifie sur cette requete");
    }
    return utilisateur;
  }
}
