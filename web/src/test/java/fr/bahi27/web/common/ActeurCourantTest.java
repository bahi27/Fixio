package fr.bahi27.web.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ActeurCourantTest {

  @Test
  void l_acteur_est_l_utilisateur_connecte_et_son_adresse() {
    MockHttpServletRequest requete = new MockHttpServletRequest();
    requete.setRemoteAddr("203.0.113.9");
    requete.setAttribute(
        UtilisateurCourant.ATTRIBUT_UTILISATEUR,
        new Utilisateur(
            12L,
            "admin@exemple.fr",
            "hache",
            "Admin",
            "Alice",
            null,
            Role.ADMIN,
            StatutUtilisateur.ACTIF,
            Instant.now(),
            Instant.now()));

    assertEquals(new Acteur(12L, "203.0.113.9"), ActeurCourant.depuis(requete));
  }
}
