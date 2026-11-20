package fr.bahi27.web.common;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

class RolesInterceptorTest {

  private final RolesInterceptor interceptor = new RolesInterceptor();

  @Test
  void laissePasserUnRoleAutorise() throws Exception {
    assertTrue(interceptor.preHandle(requete(Role.ARTISAN), reponse(), methode("consulter")));
  }

  @Test
  void refuseUnRoleNonAutorise() throws Exception {
    MockHttpServletRequest requete = requete(Role.ADMIN);

    assertThrows(
        AccesRefuseException.class,
        () -> interceptor.preHandle(requete, reponse(), methode("consulter")));
  }

  @Test
  void laissePasserUnEndpointSansAnnotation() throws Exception {
    assertTrue(interceptor.preHandle(requete(Role.ADMIN), reponse(), methode("libre")));
  }

  private MockHttpServletResponse reponse() {
    return new MockHttpServletResponse();
  }

  private MockHttpServletRequest requete(Role role) {
    Utilisateur utilisateur = new Utilisateur("a@b.fr", "hache", "Dupont", "Jean", null, role);
    MockHttpServletRequest requete = new MockHttpServletRequest();
    requete.setAttribute(AuthentificationFilter.ATTRIBUT_UTILISATEUR, utilisateur);
    return requete;
  }

  private HandlerMethod methode(String nom) throws NoSuchMethodException {
    return new HandlerMethod(new ControleurExemple(), ControleurExemple.class.getMethod(nom));
  }

  static class ControleurExemple {

    @RolesAutorises({Role.CLIENT, Role.ARTISAN})
    public void consulter() {}

    public void libre() {}
  }
}
