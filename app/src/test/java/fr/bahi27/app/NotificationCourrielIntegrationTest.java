package fr.bahi27.app;

import static fr.bahi27.app.support.FauxCourrielConfiguration.pour;
import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.MissionsDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.common.MessageCourriel;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Nouvelle offre au client, acceptation a l'artisan : seulement aux adresses confirmees. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class NotificationCourrielIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private JdbcTemplate jdbcTemplate;

  @Test
  void offre_et_acceptation_previennent_les_adresses_confirmees_sans_coordonnees()
      throws Exception {
    RequetesHttp requetes = new RequetesHttp(port);
    ComptesDeTest comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    Long specialiteId = comptes.specialite(0);
    String client =
        comptes.inscrireEtConnecter(
            "notif.client@exemple.fr", "CLIENT", "Clientissime", "Ines", "0677889900");
    String artisan =
        comptes.creerArtisan(
            "notif.artisan@exemple.fr", specialiteId, true, "Legalissime", "Hugo", "0611009988");
    confirmer("notif.client@exemple.fr");
    confirmer("notif.artisan@exemple.fr");
    Long demandeId =
        new DemandesDeTest(requetes, comptes)
            .creerEtPublier(client, specialiteId, "Fuite", "9 rue Z");

    Long missionId = new MissionsDeTest(requetes).creer(client, artisan, demandeId);

    MessageCourriel offre = dernier("notif.client@exemple.fr", "Nouvelle offre");
    assertThat(offre.corps()).contains("https://fixio.test/demandes/" + demandeId);
    MessageCourriel acceptee = dernier("notif.artisan@exemple.fr", "acceptee");
    assertThat(acceptee.corps()).contains("https://fixio.test/artisan/missions/" + missionId);
    assertThat(offre.corps() + acceptee.corps())
        .doesNotContain("Legalissime", "Clientissime", "0677889900", "0611009988", "9 rue Z")
        .doesNotContainPattern("\\d{14}");
  }

  @Test
  void une_adresse_non_confirmee_ne_recoit_aucune_notification() throws Exception {
    RequetesHttp requetes = new RequetesHttp(port);
    ComptesDeTest comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    Long specialiteId = comptes.specialite(0);
    String client = comptes.inscrireEtConnecter("notif.muet@exemple.fr", "CLIENT");
    String artisan = comptes.creerArtisan("notif.muet.art@exemple.fr", specialiteId, true);
    Long demandeId =
        new DemandesDeTest(requetes, comptes)
            .creerEtPublier(client, specialiteId, "Fuite", "1 rue");

    new MissionsDeTest(requetes).creer(client, artisan, demandeId);

    assertThat(pour("notif.muet@exemple.fr"))
        .extracting(MessageCourriel::sujet)
        .containsOnly("Confirmez votre adresse email");
    assertThat(pour("notif.muet.art@exemple.fr"))
        .extracting(MessageCourriel::sujet)
        .doesNotContain("Votre offre a ete acceptee");
  }

  private void confirmer(String email) {
    jdbcTemplate.update("UPDATE utilisateur SET email_confirme_le = now() WHERE email = ?", email);
  }

  private static MessageCourriel dernier(String email, String sujet) {
    return pour(email).stream()
        .filter(message -> message.sujet().contains(sujet))
        .reduce((premier, second) -> second)
        .orElseThrow();
  }
}
