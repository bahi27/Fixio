package fr.bahi27.web.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class UtilisateurCourantTest {

  @Test
  void retrouve_l_utilisateur_depose_par_le_filtre() {
    MockHttpServletRequest requete = new MockHttpServletRequest();
    Utilisateur utilisateur =
        new Utilisateur("jean@exemple.fr", "hache", "Dupont", "Jean", null, Role.CLIENT);
    requete.setAttribute(AuthentificationFilter.ATTRIBUT_UTILISATEUR, utilisateur);

    assertEquals(utilisateur, UtilisateurCourant.depuis(requete));
  }

  @Test
  void refuse_une_requete_sans_utilisateur() {
    assertThrows(
        IllegalStateException.class, () -> UtilisateurCourant.depuis(new MockHttpServletRequest()));
  }
}
