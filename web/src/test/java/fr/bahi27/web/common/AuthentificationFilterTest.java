package fr.bahi27.web.common;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.application.user.AuthentificationService;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import jakarta.servlet.FilterChain;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;

class AuthentificationFilterTest {

  private static final String JETON_VALIDE = "jeton-valide";

  private Utilisateur utilisateur;
  private AuthentificationFilter filtre;

  @BeforeEach
  void preparer() {
    utilisateur = new Utilisateur("jean@exemple.fr", "hache", "Dupont", "Jean", null, Role.CLIENT);
    filtre = new AuthentificationFilter(new ServiceAuthentificationFixe(), new ObjectMapper());
  }

  @Test
  void refuse_une_requete_sans_entete_authorization() throws Exception {
    MockHttpServletRequest requete = new MockHttpServletRequest("GET", "/api/utilisateurs/moi");
    MockHttpServletResponse reponse = new MockHttpServletResponse();
    AtomicBoolean chaineAppelee = new AtomicBoolean(false);

    filtre.doFilter(requete, reponse, chaineQuiNote(chaineAppelee));

    assertThat(reponse.getStatus()).isEqualTo(401);
    assertThat(reponse.getContentAsString()).contains("Authentification requise");
    assertThat(chaineAppelee).isFalse();
  }

  @Test
  void refuse_un_entete_sans_prefixe_bearer() throws Exception {
    MockHttpServletRequest requete = new MockHttpServletRequest("GET", "/api/utilisateurs/moi");
    requete.addHeader("Authorization", "Basic abc");
    MockHttpServletResponse reponse = new MockHttpServletResponse();

    filtre.doFilter(requete, reponse, chaineQuiNote(new AtomicBoolean(false)));

    assertThat(reponse.getStatus()).isEqualTo(401);
  }

  @Test
  void refuse_un_jeton_inconnu() throws Exception {
    MockHttpServletRequest requete = new MockHttpServletRequest("GET", "/api/utilisateurs/moi");
    requete.addHeader("Authorization", "Bearer jeton-inconnu");
    MockHttpServletResponse reponse = new MockHttpServletResponse();

    filtre.doFilter(requete, reponse, chaineQuiNote(new AtomicBoolean(false)));

    assertThat(reponse.getStatus()).isEqualTo(401);
  }

  @Test
  void depose_l_utilisateur_et_laisse_passer_un_jeton_valide() throws Exception {
    MockHttpServletRequest requete = new MockHttpServletRequest("GET", "/api/utilisateurs/moi");
    requete.addHeader("Authorization", "Bearer  " + JETON_VALIDE);
    MockHttpServletResponse reponse = new MockHttpServletResponse();
    AtomicBoolean chaineAppelee = new AtomicBoolean(false);

    filtre.doFilter(requete, reponse, chaineQuiNote(chaineAppelee));

    assertThat(chaineAppelee).isTrue();
    assertThat(requete.getAttribute(AuthentificationFilter.ATTRIBUT_UTILISATEUR))
        .isSameAs(utilisateur);
  }

  @Test
  void ne_filtre_pas_les_routes_publiques_d_authentification() throws Exception {
    MockHttpServletRequest inscription =
        new MockHttpServletRequest("POST", "/api/auth/inscription");
    MockHttpServletRequest connexion = new MockHttpServletRequest("POST", "/api/auth/connexion");
    MockHttpServletRequest protege = new MockHttpServletRequest("GET", "/api/utilisateurs/moi");

    assertThat(filtre.shouldNotFilter(inscription)).isTrue();
    assertThat(filtre.shouldNotFilter(connexion)).isTrue();
    assertThat(filtre.shouldNotFilter(protege)).isFalse();
  }

  private static FilterChain chaineQuiNote(AtomicBoolean appelee) {
    return (requete, reponse) -> appelee.set(true);
  }

  private final class ServiceAuthentificationFixe extends AuthentificationService {

    private ServiceAuthentificationFixe() {
      super(null, null, null);
    }

    @Override
    public Optional<Utilisateur> authentifier(String jeton) {
      return JETON_VALIDE.equals(jeton) ? Optional.of(utilisateur) : Optional.empty();
    }
  }
}
