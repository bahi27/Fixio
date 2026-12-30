package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.app.support.SiretsDeTest;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;

/** Un administrateur invite un artisan, qui cree son compte avec le lien recu par SMS. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class InvitationArtisanIntegrationTest {

  private static final String INVITATIONS = "/api/admin/invitations";
  private static final String LECTURE = "/api/auth/invitation";
  private static final String ACCEPTATION = "/api/auth/invitation/acceptation";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private JdbcTemplate jdbcTemplate;

  private final String siret = SiretsDeTest.unique();
  private RequetesHttp requetes;
  private ComptesDeTest comptes;

  @BeforeEach
  void preparer() {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
  }

  @Test
  void l_artisan_invite_confirme_sa_fiche_puis_se_connecte_avec_son_profil_a_verifier()
      throws Exception {
    String jeton = inviter("admin.invite@exemple.fr");

    HttpResponse<String> fiche = lire(jeton);
    assertThat(fiche.statusCode()).isEqualTo(200);
    assertThat(accepter(jeton, "invite@exemple.fr").statusCode()).isEqualTo(204);

    String profil =
        requetes
            .envoyer(
                "GET", "/api/artisans/moi/profil", null, comptes.connecter("invite@exemple.fr"))
            .body();
    assertThat(profil)
        .contains("\"statutVerification\":\"EN_ATTENTE\"", siret, "\"anneesExperience\":3");
    assertThat(lire(jeton).statusCode()).isEqualTo(400);
  }

  @Test
  void la_fiche_ne_montre_que_ce_que_l_administrateur_a_saisi() throws Exception {
    String jeton = inviter("admin.champs@exemple.fr");

    assertThat(new ObjectMapper().readTree(lire(jeton).body()).propertyNames())
        .containsExactlyInAnyOrder(
            "numeroSiret", "telephone", "nomAffichage", "villeIntervention", "specialiteId");
  }

  @Test
  void si_l_email_est_deja_pris_rien_n_est_cree_et_le_lien_reste_valable() throws Exception {
    String jeton = inviter("admin.pris@exemple.fr");
    comptes.inscrireEtConnecter("pris@exemple.fr", "CLIENT");

    assertThat(accepter(jeton, "pris@exemple.fr").statusCode()).isEqualTo(400);

    assertThat(lire(jeton).statusCode()).isEqualTo(200);
  }

  @Test
  void si_le_siret_a_ete_pris_entre_temps_le_compte_n_est_pas_cree() throws Exception {
    String jeton = inviter("admin.annule@exemple.fr");
    String autre = comptes.inscrireEtConnecter("plus.rapide@exemple.fr", "ARTISAN");
    String profil =
        "{\"nomAffichage\":\"Plus rapide\",\"numeroSiret\":\"%s\",\"villeIntervention\":\"Lyon\"}"
            .formatted(siret);
    assertThat(requetes.envoyer("POST", "/api/artisans/moi/profil", profil, autre).statusCode())
        .isEqualTo(201);

    assertThat(accepter(jeton, "annule@exemple.fr").statusCode()).isEqualTo(400);

    assertThat(utilisateurRepository.trouverParEmail("annule@exemple.fr")).isEmpty();
  }

  @Test
  void un_lien_expire_ou_inconnu_est_refuse_avec_le_meme_message() throws Exception {
    String jeton = inviter("admin.expire@exemple.fr");
    jdbcTemplate.update(
        "UPDATE invitation_artisan SET expire_le = now() WHERE numero_siret = ?", siret);

    for (String refuse : new String[] {jeton, "jeton-qui-n-existe-pas"}) {
      assertThat(lire(refuse).statusCode()).isEqualTo(400);
      assertThat(lire(refuse).body()).contains("Ce lien n'est plus valable");
      assertThat(accepter(refuse, "expire@exemple.fr").statusCode()).isEqualTo(400);
    }
  }

  @Test
  void seul_un_administrateur_invite() throws Exception {
    assertThat(demanderInvitation(null).statusCode()).isEqualTo(401);
    for (String role : new String[] {"CLIENT", "ARTISAN"}) {
      String jeton = comptes.inscrireEtConnecter(role + ".invite@exemple.fr", role);
      assertThat(demanderInvitation(jeton).statusCode()).isEqualTo(403);
    }
  }

  @Test
  void une_fiche_incomplete_est_refusee() throws Exception {
    String admin = comptes.connecterAdministrateur("admin.incomplet@exemple.fr");

    assertThat(requetes.envoyer("POST", INVITATIONS, "{}", admin).statusCode()).isEqualTo(400);
  }

  private String inviter(String emailAdmin) throws Exception {
    HttpResponse<String> reponse = demanderInvitation(comptes.connecterAdministrateur(emailAdmin));
    assertThat(reponse.statusCode()).isEqualTo(201);
    String lien = new ObjectMapper().readTree(reponse.body()).get("lien").asString();
    return lien.substring(lien.indexOf("#jeton=") + "#jeton=".length());
  }

  private HttpResponse<String> demanderInvitation(String jeton) throws Exception {
    String corps =
        """
        {"numeroSiret":"%s","telephone":"0611223344","nomAffichage":"Plomberie Durand",
         "villeIntervention":"Lyon","specialiteId":%d}
        """
            .formatted(siret, comptes.specialite(0));
    return requetes.envoyer("POST", INVITATIONS, corps, jeton);
  }

  private HttpResponse<String> lire(String jeton) throws Exception {
    return requetes.envoyer("POST", LECTURE, "{\"jeton\":\"%s\"}".formatted(jeton), null);
  }

  private HttpResponse<String> accepter(String jeton, String email) throws Exception {
    return requetes.envoyer("POST", ACCEPTATION, acceptation(jeton, email), null);
  }

  private String acceptation(String jeton, String email) {
    return """
        {"jeton":"%s","email":"%s","motDePasse":"%s","nom":"Durand","prenom":"Luc",
         "tarifHoraireIndicatifCentimes":4500,"anneesExperience":3}
        """
        .formatted(jeton, email, ComptesDeTest.MOT_DE_PASSE);
  }
}
