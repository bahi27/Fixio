package fr.bahi27.app;

import static fr.bahi27.app.support.FauxCourrielConfiguration.pour;
import static fr.bahi27.app.support.MissionsDeTest.CLIENT;
import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.MissionsDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.common.MessageCourriel;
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

/** Notifications dans le site (pastille, liste, lecture) et choix des emails recus. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class NotificationsIntegrationTest {

  private static final String NOTIFICATIONS = "/api/utilisateurs/moi/notifications";
  private static final String PREFERENCES = "/api/utilisateurs/moi/preferences-notification";
  private static final String SUJET_MESSAGE = "Nouveau message sur votre mission";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private JdbcTemplate jdbcTemplate;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;
  private String client;
  private String artisan;
  private String emailArtisan;
  private Long missionId;

  /** L'artisan a deja deux notifications : la demande publiee, puis son offre acceptee. */
  @BeforeEach
  void preparer() throws Exception {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    Long specialiteId = comptes.specialite(0);
    client =
        comptes.inscrireEtConnecter(
            email("notif.client"), "CLIENT", "Clientissime", "Lea", "0600000021");
    emailArtisan = email("notif.artisan");
    artisan =
        comptes.creerArtisan(
            emailArtisan, specialiteId, true, "Legalissime", "Hortense", "0600000022");
    jdbcTemplate.update(
        "UPDATE utilisateur SET email_confirme_le = now() WHERE email = ?", emailArtisan);
    Long demandeId =
        new DemandesDeTest(requetes, comptes)
            .creerEtPublier(client, specialiteId, "Fuite", "12 rue Cachee");
    missionId = new MissionsDeTest(requetes).creer(client, artisan, demandeId);
  }

  @Test
  void l_acceptation_apparait_dans_la_liste_sans_coordonnees() throws Exception {
    String liste = requetes.envoyer("GET", NOTIFICATIONS, null, artisan).body();

    assertThat(liste)
        .contains("\"type\":\"OFFRE_ACCEPTEE\",\"cibleId\":" + missionId, "\"lue\":false")
        .doesNotContain("Lea", "Clientissime", "0600000021", "12 rue", "@");
    assertThat(nonLues(artisan)).isEqualTo(2);
    assertThat(requetes.envoyer("GET", NOTIFICATIONS + "?taille=51", null, artisan).statusCode())
        .isEqualTo(400);
  }

  @Test
  void l_artisan_d_une_ville_proche_est_prevenu_d_une_nouvelle_demande() throws Exception {
    demenager("Villeurbanne");
    Long demandeId =
        new DemandesDeTest(requetes, comptes)
            .creerEtPublier(client, comptes.specialite(0), "Robinet", "14 rue Cachee");

    assertThat(requetes.envoyer("GET", NOTIFICATIONS, null, artisan).body())
        .contains("\"type\":\"NOUVELLE_DEMANDE\",\"cibleId\":" + demandeId, "\"titre\":\"Robinet\"")
        .doesNotContain("Lea", "Clientissime", "0600000021", "14 rue", "@");
    assertThat(pour(emailArtisan))
        .filteredOn(email -> email.sujet().equals("Nouvelle demande près de chez vous"))
        .hasSize(2);
  }

  @Test
  void a_plus_de_100_km_l_artisan_n_est_pas_prevenu_et_ne_voit_pas_la_demande() throws Exception {
    demenager("Lille");
    Long demandeId =
        new DemandesDeTest(requetes, comptes)
            .creerEtPublier(client, comptes.specialite(0), "Lointaine", "14 rue Cachee");

    String chemin = "/api/artisans/moi/demandes";
    assertThat(nonLues(artisan)).isEqualTo(2);
    assertThat(requetes.envoyer("GET", chemin, null, artisan).body()).doesNotContain("Lointaine");
    assertThat(requetes.envoyer("GET", chemin + "/" + demandeId, null, artisan).statusCode())
        .isEqualTo(404);
  }

  @Test
  void des_messages_non_lus_ne_donnent_qu_un_email_puis_tout_se_marque_lu() throws Exception {
    ecrire("Premier");
    ecrire("Second");

    assertThat(nonLues(artisan)).isEqualTo(4);
    assertThat(emailsDeMessage()).isEqualTo(1);
    Long notificationId =
        ComptesDeTest.premierId(requetes.envoyer("GET", NOTIFICATIONS, null, artisan).body());
    HttpResponse<String> lue = marquerLue(artisan, notificationId);
    assertThat(lue.body()).contains("\"lue\":true");
    assertThat(marquerLue(client, notificationId).statusCode()).isEqualTo(404);
    assertThat(requetes.envoyer("POST", NOTIFICATIONS + "/lues", null, artisan).statusCode())
        .isEqualTo(204);
    assertThat(nonLues(artisan)).isZero();
  }

  @Test
  void sans_email_de_messages_la_notification_reste_dans_le_site() throws Exception {
    assertThat(requetes.envoyer("GET", PREFERENCES, null, artisan).body())
        .isEqualTo("{\"offres\":true,\"messages\":true,\"missions\":true}");
    String choix = "{\"offres\":true,\"messages\":false,\"missions\":true}";

    assertThat(requetes.envoyer("PUT", PREFERENCES, choix, artisan).body()).isEqualTo(choix);
    ecrire("Silencieux");

    assertThat(emailsDeMessage()).isZero();
    assertThat(nonLues(artisan)).isEqualTo(3);
    assertThat(requetes.envoyer("PUT", PREFERENCES, "{\"offres\":true}", artisan).statusCode())
        .isEqualTo(400);
  }

  @Test
  void le_client_lit_le_prix_et_l_artisan_de_l_offre_recue() throws Exception {
    String liste = requetes.envoyer("GET", NOTIFICATIONS, null, client).body();

    assertThat(liste)
        .contains("\"type\":\"NOUVELLE_OFFRE\"", "\"titre\":\"Fuite\"")
        .containsPattern("\"prixCentimes\":\\d+")
        .doesNotContain("Hortense", "0600000022", "@");
  }

  @Test
  void le_message_se_lit_dans_la_notification_puis_disparait_une_fois_supprime() throws Exception {
    String chemin = CLIENT + "/" + missionId + "/messages";
    String ecrit =
        requetes.envoyer("POST", chemin, "{\"contenu\":\"Je serai en retard\"}", client).body();

    assertThat(requetes.envoyer("GET", NOTIFICATIONS, null, artisan).body())
        .contains("\"type\":\"NOUVEAU_MESSAGE\"", "\"extrait\":\"Je serai en retard\"")
        .doesNotContain("Lea", "Clientissime", "0600000021");

    Long messageId = ComptesDeTest.premierId(ecrit);
    assertThat(requetes.envoyer("DELETE", chemin + "/" + messageId, null, client).statusCode())
        .isEqualTo(200);
    String apres = requetes.envoyer("GET", NOTIFICATIONS, null, artisan).body();
    assertThat(apres).doesNotContain("NOUVEAU_MESSAGE", "Je serai en retard");
    assertThat(nonLues(artisan)).isEqualTo(2);
  }

  @Test
  void sans_jeton_ou_en_administrateur_l_acces_est_refuse() throws Exception {
    String admin = comptes.connecterAdministrateur(email("notif.admin"));
    assertThat(requetes.envoyer("GET", NOTIFICATIONS, null, admin).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", PREFERENCES, null, admin).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", NOTIFICATIONS, null, null).statusCode()).isEqualTo(401);
    assertThat(marquerLue(artisan, 999999L).statusCode()).isEqualTo(404);
  }

  private void demenager(String ville) {
    jdbcTemplate.update(
        "UPDATE profil_artisan SET ville_intervention = ?"
            + " WHERE utilisateur_id = (SELECT id FROM utilisateur WHERE email = ?)",
        ville,
        emailArtisan);
  }

  private void ecrire(String texte) throws Exception {
    String chemin = CLIENT + "/" + missionId + "/messages";
    HttpResponse<String> reponse =
        requetes.envoyer("POST", chemin, "{\"contenu\":\"" + texte + "\"}", client);
    assertThat(reponse.statusCode()).isEqualTo(201);
  }

  private long emailsDeMessage() {
    return pour(emailArtisan).stream()
        .map(MessageCourriel::sujet)
        .filter(SUJET_MESSAGE::equals)
        .count();
  }

  private HttpResponse<String> marquerLue(String jeton, Long notificationId) throws Exception {
    return requetes.envoyer("POST", NOTIFICATIONS + "/" + notificationId + "/lue", null, jeton);
  }

  private int nonLues(String jeton) throws Exception {
    String corps = requetes.envoyer("GET", NOTIFICATIONS + "/non-lues", null, jeton).body();
    return Integer.parseInt(corps.replaceAll("\\D", ""));
  }

  private static String email(String prefixe) {
    return prefixe + System.nanoTime() + "@exemple.fr";
  }
}
