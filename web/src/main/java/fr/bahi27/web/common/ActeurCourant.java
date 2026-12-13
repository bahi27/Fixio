package fr.bahi27.web.common;

import fr.bahi27.domain.common.Acteur;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Auteur d'une action pour le journal d'audit : l'utilisateur connecte et son adresse IP. Derriere
 * le reverse proxy, l'adresse vient de {@code X-Forwarded-For} seulement si le proxy est de
 * confiance (voir {@code server.forward-headers-strategy}).
 */
public final class ActeurCourant {

  private ActeurCourant() {}

  public static Acteur depuis(HttpServletRequest requete) {
    return new Acteur(UtilisateurCourant.depuis(requete).getId(), requete.getRemoteAddr());
  }
}
