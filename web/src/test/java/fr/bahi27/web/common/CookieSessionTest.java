package fr.bahi27.web.common;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class CookieSessionTest {

  private final CookieSession production = new CookieSession(true);
  private final CookieSession developpement = new CookieSession(false);

  @Test
  void en_production_le_cookie_porte_tous_ses_attributs_de_protection() {
    assertThat(production.creer("abc"))
        .startsWith("__Host-bahi27_session=abc; Path=/; Max-Age=86400;")
        .contains("; Secure", "; HttpOnly", "; SameSite=Strict")
        .doesNotContain("Domain");
  }

  @Test
  void en_developpement_seul_https_n_est_pas_exige() {
    assertThat(developpement.creer("abc"))
        .startsWith("bahi27_session=abc; Path=/")
        .contains("; HttpOnly", "; SameSite=Strict")
        .doesNotContain("Secure");
  }

  @Test
  void effacer_fait_expirer_le_cookie_tout_de_suite() {
    assertThat(production.effacer()).startsWith("__Host-bahi27_session=; Path=/; Max-Age=0;");
  }

  @Test
  void seul_le_cookie_de_session_est_lu() {
    MockHttpServletRequest requete = new MockHttpServletRequest();
    assertThat(production.lire(requete)).isEmpty();

    requete.setCookies(new Cookie("bahi27_session", "autre"));
    assertThat(production.lire(requete)).isEmpty();
    requete.setCookies(new Cookie("__Host-bahi27_session", ""));
    assertThat(production.lire(requete)).isEmpty();
    requete.setCookies(new Cookie("x", "1"), new Cookie("__Host-bahi27_session", "abc"));
    assertThat(production.lire(requete)).hasValue("abc");
  }
}
