package fr.bahi27.web.user;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.application.user.AuthentificationService;
import fr.bahi27.application.user.ConnexionResultat;
import fr.bahi27.application.user.ConnexionService;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.CookieSession;
import fr.bahi27.web.common.UtilisateurCourant;
import java.lang.reflect.RecordComponent;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

class SessionControllerTest {

  private final Utilisateur utilisateur =
      new Utilisateur("jean@exemple.fr", "hache", "Dupont", "Jean", null, Role.ADMIN);

  private final SessionController controller =
      new SessionController(
          new ConnexionServiceFixe(), new AuthentificationServiceFixe(), new CookieSession(true));

  @Test
  void la_connexion_du_site_met_le_jeton_dans_le_cookie_et_pas_dans_le_corps() {
    ResponseEntity<SessionReponse> reponse =
        controller.connecterLeSite(new ConnexionRequete("jean@exemple.fr", "motdepasse-solide"));

    assertThat(reponse.getHeaders().getFirst("Set-Cookie"))
        .startsWith("__Host-bahi27_session=jeton-abc;");
    assertThat(reponse.getBody().utilisateur().email()).isEqualTo("jean@exemple.fr");
    assertThat(SessionReponse.class.getRecordComponents())
        .extracting(RecordComponent::getName)
        .containsExactly("utilisateur");
  }

  @Test
  void la_session_et_le_jeton_csrf_viennent_de_la_requete_courante() {
    MockHttpServletRequest requete = new MockHttpServletRequest();
    requete.setAttribute(UtilisateurCourant.ATTRIBUT_UTILISATEUR, utilisateur);
    requete.setAttribute(UtilisateurCourant.ATTRIBUT_JETON, "jeton-abc");

    assertThat(controller.consulter(requete).utilisateur().role()).isEqualTo(Role.ADMIN);
    assertThat(controller.jetonCsrf(requete).jetonCsrf()).isEqualTo("csrf de jeton-abc");
  }

  private final class ConnexionServiceFixe extends ConnexionService {

    private ConnexionServiceFixe() {
      super(null, null, null, null);
    }

    @Override
    public ConnexionResultat connecter(String email, String motDePasse) {
      return new ConnexionResultat("jeton-abc", utilisateur);
    }
  }

  private static final class AuthentificationServiceFixe extends AuthentificationService {

    private AuthentificationServiceFixe() {
      super(null, null, null);
    }

    @Override
    public String jetonCsrf(String jeton) {
      return "csrf de " + jeton;
    }
  }
}
