package fr.bahi27.web.common;

import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/** Refuse un endpoint quand le role de l'utilisateur n'est pas dans @RolesAutorises. */
public class RolesInterceptor implements HandlerInterceptor {

  @Override
  public boolean preHandle(
      HttpServletRequest requete, HttpServletResponse reponse, Object gestionnaire) {
    RolesAutorises autorises = chercherAnnotation(gestionnaire);
    if (autorises == null) {
      return true;
    }
    Utilisateur utilisateur = UtilisateurCourant.depuis(requete);
    for (Role role : autorises.value()) {
      if (role == utilisateur.getRole()) {
        return true;
      }
    }
    throw new AccesRefuseException();
  }

  private RolesAutorises chercherAnnotation(Object gestionnaire) {
    if (!(gestionnaire instanceof HandlerMethod methode)) {
      return null;
    }
    RolesAutorises surLaMethode = methode.getMethodAnnotation(RolesAutorises.class);
    return surLaMethode != null
        ? surLaMethode
        : methode.getBeanType().getAnnotation(RolesAutorises.class);
  }
}
