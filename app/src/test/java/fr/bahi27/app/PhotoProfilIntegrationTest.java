package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.MissionsDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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

/** Qui voit la photo de qui, lancement reel sans profil (production). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class PhotoProfilIntegrationTest {

  private static final String SIENNE = "/api/utilisateurs/moi/photo";
  private static final Pattern ADRESSE = Pattern.compile("\"(?:\\w*[pP]hoto)\":\"([^\"]+)\"");

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  private static int numero;

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private JdbcTemplate jdbcTemplate;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;
  private DemandesDeTest demandes;
  private MissionsDeTest missions;
  private Long specialiteId;
  private String client;
  private String artisan;

  @BeforeEach
  void preparer() throws Exception {
    numero++;
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    demandes = new DemandesDeTest(requetes, comptes);
    missions = new MissionsDeTest(requetes);
    specialiteId = comptes.specialite(0);
    client = comptes.inscrireEtConnecter(email("client"), "CLIENT");
    artisan = comptes.creerArtisan(email("artisan"), specialiteId, true);
  }

  @Test
  void le_titulaire_met_lit_et_retire_sa_photo() throws Exception {
    assertThat(obtenir(SIENNE, client).statusCode()).isEqualTo(404);

    HttpResponse<String> envoi = envoyer(client, DemandesDeTest.PNG);

    assertThat(envoi.statusCode()).isEqualTo(200);
    assertThat(obtenir("/api/auth/session", client).body()).contains(adresse(envoi.body()));
    HttpResponse<byte[]> lue = requetes.telecharger(adresse(envoi.body()), client);
    assertThat(lue.statusCode()).isEqualTo(200);
    assertThat(lue.headers().firstValue("Content-Type")).contains("image/png");
    assertThat(lue.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
    assertThat(lue.headers().firstValue("Cache-Control").orElseThrow()).contains("no-store");
    assertThat(requetes.envoyer("DELETE", SIENNE, null, client).statusCode()).isEqualTo(204);
    assertThat(obtenir(SIENNE, client).statusCode()).isEqualTo(404);
    assertThat(obtenir("/api/auth/session", client).body()).contains("\"photo\":null");
  }

  @Test
  void un_fichier_qui_n_est_pas_une_image_est_refuse_malgre_son_nom() throws Exception {
    byte[] page = "<script>alert(1)</script>".getBytes(StandardCharsets.US_ASCII);

    HttpResponse<String> refus =
        requetes.envoyerFichier(SIENNE, "moi.png", "image/png", page, client);

    assertThat(refus.statusCode()).isEqualTo(400);
    assertThat(obtenir(SIENNE, client).statusCode()).isEqualTo(404);
  }

  @Test
  void le_client_voit_la_photo_de_l_artisan_des_qu_il_a_recu_son_offre() throws Exception {
    envoyer(artisan, DemandesDeTest.PNG);
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "1 rue A");
    missions.proposer(artisan, demandeId);
    String offres = DemandesDeTest.DEMANDES + "/" + demandeId + "/offres";

    String photo = adresse(obtenir(offres, client).body());

    assertThat(requetes.telecharger(photo, client).statusCode()).isEqualTo(200);
    assertThat(obtenir("/api/clients/moi/accueil", client).body()).contains(photo);
    String intrus = comptes.inscrireEtConnecter(email("intrus"), "CLIENT");
    assertThat(obtenir(photo, intrus).statusCode()).isEqualTo(404);
    assertThat(obtenir(offres + "/999999/photo", client).statusCode()).isEqualTo(404);
    assertThat(obtenir(photo, artisan).statusCode()).isEqualTo(403);
    assertThat(obtenir(photo, null).statusCode()).isEqualTo(401);
  }

  @Test
  void seul_l_artisan_de_la_mission_voit_la_photo_du_client() throws Exception {
    envoyer(client, DemandesDeTest.PNG);
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "1 rue A");
    assertThat(obtenir("/api/artisans/moi/demandes/" + demandeId, artisan).body())
        .doesNotContainIgnoringCase("/photo");
    Long missionId = missions.creer(client, artisan, demandeId);
    String detail = "/api/artisans/moi/missions/" + missionId;

    String photo = adresse(obtenir(detail, artisan).body());

    assertThat(requetes.telecharger(photo, artisan).statusCode()).isEqualTo(200);
    String autre = comptes.creerArtisan(email("autre"), specialiteId, true);
    assertThat(obtenir(photo, autre).statusCode()).isEqualTo(404);
    assertThat(obtenir("/api/artisans/moi/missions/999999/photo", artisan).statusCode())
        .isEqualTo(404);
    assertThat(obtenir(photo, client).statusCode()).isEqualTo(403);
    assertThat(obtenir(photo, null).statusCode()).isEqualTo(401);
  }

  @Test
  void la_photo_est_dans_l_export_et_disparait_avec_le_compte() throws Exception {
    envoyer(client, DemandesDeTest.PNG);
    assertThat(obtenir("/api/utilisateurs/moi/export", client).body())
        .contains("data:image/png;base64,");

    String corps = "{\"motDePasse\":\"%s\"}".formatted(ComptesDeTest.MOT_DE_PASSE);
    HttpResponse<String> suppression =
        requetes.envoyer("POST", "/api/utilisateurs/moi/suppression", corps, client);

    assertThat(suppression.statusCode()).isEqualTo(204);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM utilisateur WHERE photo_cle IS NOT NULL"
                    + " AND email LIKE 'compte-supprime-%'",
                Integer.class))
        .isZero();
  }

  @Test
  void sans_jeton_mauvais_role_jeton_expire_revoque_ou_compte_desactive() throws Exception {
    assertThat(envoyer(null, DemandesDeTest.PNG).statusCode()).isEqualTo(401);
    String admin = comptes.connecterAdministrateur(email("admin"));
    assertThat(envoyer(admin, DemandesDeTest.PNG).statusCode()).isEqualTo(403);

    String revoque = comptes.inscrireEtConnecter(email("revoque"), "CLIENT");
    requetes.envoyer("POST", "/api/auth/deconnexion", null, revoque);
    String desactive = comptes.inscrireEtConnecter(email("desactive"), "CLIENT");
    requetes.envoyer("DELETE", "/api/utilisateurs/moi", null, desactive);
    String expire = comptes.inscrireEtConnecter(email("expire"), "CLIENT");
    jdbcTemplate.update("UPDATE jeton SET expire_le = now() - interval '1 second'");
    for (String jeton : List.of(revoque, desactive, expire)) {
      assertThat(obtenir(SIENNE, jeton).statusCode()).isEqualTo(401);
      assertThat(envoyer(jeton, DemandesDeTest.PNG).statusCode()).isEqualTo(401);
      assertThat(requetes.envoyer("DELETE", SIENNE, null, jeton).statusCode()).isEqualTo(401);
    }
  }

  private HttpResponse<String> envoyer(String jeton, byte[] image) throws Exception {
    return requetes.envoyerFichier(SIENNE, "moi.png", "image/png", image, jeton);
  }

  private HttpResponse<String> obtenir(String chemin, String jeton) throws Exception {
    return requetes.envoyer("GET", chemin, null, jeton);
  }

  private static String email(String nom) {
    return "photo." + nom + numero + "@exemple.fr";
  }

  private static String adresse(String corps) {
    Matcher trouvee = ADRESSE.matcher(corps);
    assertThat(trouvee.find()).as(corps).isTrue();
    return trouvee.group(1);
  }
}
