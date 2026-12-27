package fr.bahi27.app;

import static fr.bahi27.app.support.MissionsDeTest.ARTISAN;
import static fr.bahi27.app.support.MissionsDeTest.CLIENT;
import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.MissionsDeTest;
import fr.bahi27.app.support.RequetesHttp;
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

/** Messagerie d'une mission par HTTP : echange, coordonnees refusees, signalement, debit. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class MessagerieIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private JdbcTemplate jdbcTemplate;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;
  private MissionsDeTest missions;
  private String client;
  private String artisan;
  private Long missionId;

  @BeforeEach
  void preparer() throws Exception {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    missions = new MissionsDeTest(requetes);
    Long specialiteId = comptes.specialite(0);
    client =
        comptes.inscrireEtConnecter(
            email("msg.client"), "CLIENT", "Clientissime", "Lea", "0600000011");
    artisan =
        comptes.creerArtisan(
            email("msg.artisan"), specialiteId, true, "Legalissime", "Hortense", "0600000012");
    Long demandeId =
        new DemandesDeTest(requetes, comptes)
            .creerEtPublier(client, specialiteId, "Fuite", "12 rue Cachee");
    missionId = missions.creer(client, artisan, demandeId);
  }

  @Test
  void client_et_artisan_echangent_sans_rien_reveler_l_un_de_l_autre() throws Exception {
    HttpResponse<String> ecrit = ecrire(CLIENT, client, "Bonjour, demain matin ?");
    assertThat(ecrit.statusCode()).isEqualTo(201);
    assertThat(ecrire(ARTISAN, artisan, "Oui, vers 9h").statusCode()).isEqualTo(201);

    String vuParLArtisan = lire(ARTISAN, artisan).body();
    assertThat(vuParLArtisan)
        .contains("\"total\":2", "Bonjour, demain matin ?", "\"deMoi\":false", "\"deMoi\":true")
        .doesNotContain("auteurId", "Lea", "Clientissime", "0600000011", "@", "12 rue");
    assertThat(lire(CLIENT, client).body()).contains("Oui, vers 9h");
    assertThat(lire(ARTISAN, artisan + "x").statusCode()).isEqualTo(401);
    assertThat(requetes.envoyer("GET", "/api/utilisateurs/moi/notifications", null, artisan).body())
        .contains("\"type\":\"NOUVEAU_MESSAGE\",\"cibleId\":" + missionId);
  }

  @Test
  void vide_trop_long_ou_avec_des_coordonnees_le_message_est_refuse() throws Exception {
    assertThat(ecrire(CLIENT, client, "Appelez le 06 12 34 56 78").statusCode()).isEqualTo(400);
    assertThat(ecrire(CLIENT, client, "Ecrivez a lea@exemple.fr").statusCode()).isEqualTo(400);
    assertThat(ecrire(CLIENT, client, "   ").statusCode()).isEqualTo(400);
    assertThat(ecrire(CLIENT, client, "a".repeat(1001)).statusCode()).isEqualTo(400);
    assertThat(lire(CLIENT, client).body()).contains("\"total\":0");
  }

  @Test
  void la_conversation_est_close_quand_la_mission_est_terminee() throws Exception {
    ecrire(CLIENT, client, "Avant la fin");
    assertThat(missions.planifier(artisan, missionId, MissionsDeTest.dans(1)).statusCode())
        .isEqualTo(200);
    assertThat(missions.agir(ARTISAN, artisan, missionId, "demarrage").statusCode()).isEqualTo(200);
    assertThat(missions.agir(ARTISAN, artisan, missionId, "fin").statusCode()).isEqualTo(200);

    assertThat(ecrire(ARTISAN, artisan, "Apres la fin").statusCode()).isEqualTo(400);
    assertThat(lire(CLIENT, client).body()).contains("\"total\":1", "Avant la fin");
  }

  @Test
  void autrui_mauvais_role_sans_jeton_et_pagination() throws Exception {
    String intrus = comptes.inscrireEtConnecter(email("msg.intrus"), "CLIENT");
    String autreArtisan = comptes.creerArtisan(email("msg.autre"), comptes.specialite(0), true);
    assertThat(lire(CLIENT, intrus).statusCode()).isEqualTo(404);
    assertThat(ecrire(CLIENT, intrus, "Coucou").statusCode()).isEqualTo(404);
    assertThat(lire(ARTISAN, autreArtisan).statusCode()).isEqualTo(404);
    assertThat(lire(ARTISAN, client).statusCode()).isEqualTo(403);
    assertThat(ecrire(CLIENT, null, "Coucou").statusCode()).isEqualTo(401);
    assertThat(requetes.envoyer("GET", chemin(CLIENT) + "?taille=51", null, client).statusCode())
        .isEqualTo(400);
    assertThat(requetes.envoyer("GET", "/api/admin/messages/signales", null, client).statusCode())
        .isEqualTo(403);
  }

  @Test
  void un_message_signale_est_masque_par_l_admin_et_journalise() throws Exception {
    Long messageId = ComptesDeTest.premierId(ecrire(CLIENT, client, "Propos deplaces").body());
    assertThat(signaler(CLIENT, client, messageId).statusCode()).isEqualTo(400);
    assertThat(signaler(ARTISAN, artisan, 999999L).statusCode()).isEqualTo(404);
    assertThat(signaler(ARTISAN, artisan, messageId).body()).contains("\"signaleParMoi\":true");

    String admin = comptes.connecterAdministrateur(email("msg.admin"));
    assertThat(requetes.envoyer("GET", "/api/admin/messages/signales", null, admin).body())
        .contains("{\"id\":" + messageId + ",", "Propos deplaces");
    assertThat(moderer(admin, messageId, "masquer").body()).contains("\"masque\":true");
    assertThat(moderer(admin, messageId, "classer").statusCode()).isEqualTo(400);
    assertThat(moderer(admin, 999999L, "masquer").statusCode()).isEqualTo(404);

    assertThat(lire(CLIENT, client).body())
        .contains("\"contenu\":null", "\"masque\":true")
        .doesNotContain("Propos deplaces");
    assertThat(journalises("MESSAGE_MASQUE", messageId)).isEqualTo(1);
  }

  @Test
  void un_signalement_sans_suite_est_classe_et_journalise() throws Exception {
    Long messageId = ComptesDeTest.premierId(ecrire(ARTISAN, artisan, "Rendez-vous ?").body());
    assertThat(signaler(CLIENT, client, messageId).statusCode()).isEqualTo(200);
    String admin = comptes.connecterAdministrateur(email("msg.admin2"));

    assertThat(moderer(admin, messageId, "classer").statusCode()).isEqualTo(200);

    assertThat(requetes.envoyer("GET", "/api/admin/messages/signales", null, admin).body())
        .doesNotContain("{\"id\":" + messageId + ",");
    assertThat(lire(CLIENT, client).body()).contains("Rendez-vous ?");
    assertThat(journalises("SIGNALEMENT_CLASSE", messageId)).isEqualTo(1);
  }

  @Test
  void le_trente_et_unieme_message_de_l_heure_est_refuse() throws Exception {
    for (int numero = 1; numero <= 30; numero++) {
      assertThat(ecrire(CLIENT, client, "Message " + numero).statusCode()).isEqualTo(201);
    }

    HttpResponse<String> refuse = ecrire(CLIENT, client, "Un de trop");

    assertThat(refuse.statusCode()).isEqualTo(429);
    assertThat(refuse.headers().firstValue("Retry-After")).isPresent();
    assertThat(ecrire(ARTISAN, artisan, "Moi je peux").statusCode()).isEqualTo(201);
  }

  @Test
  void l_auteur_supprime_son_message_meme_mission_terminee_et_le_texte_quitte_la_base()
      throws Exception {
    Long messageId = ComptesDeTest.premierId(ecrire(CLIENT, client, "Code du portail 1234").body());
    missions.planifier(artisan, missionId, MissionsDeTest.dans(1));
    missions.agir(ARTISAN, artisan, missionId, "demarrage");
    missions.agir(ARTISAN, artisan, missionId, "fin");

    HttpResponse<String> supprime = supprimer(CLIENT, client, messageId);

    assertThat(supprime.statusCode()).isEqualTo(200);
    assertThat(lire(ARTISAN, artisan).body())
        .contains("\"supprime\":true", "\"contenu\":null")
        .doesNotContain("portail");
    assertThat(contenuEnBase(messageId)).isEqualTo("Message supprime");
  }

  @Test
  void le_message_de_l_autre_ne_se_supprime_pas() throws Exception {
    Long messageId = ComptesDeTest.premierId(ecrire(CLIENT, client, "Bonjour").body());
    String intrus = comptes.inscrireEtConnecter(email("msg.suppr.intrus"), "CLIENT");

    assertThat(supprimer(ARTISAN, artisan, messageId).statusCode()).isEqualTo(400);
    assertThat(supprimer(CLIENT, intrus, messageId).statusCode()).isEqualTo(404);
    assertThat(supprimer(CLIENT, artisan, messageId).statusCode()).isEqualTo(403);
    assertThat(supprimer(CLIENT, null, messageId).statusCode()).isEqualTo(401);
    assertThat(contenuEnBase(messageId)).isEqualTo("Bonjour");
  }

  @Test
  void un_message_signale_puis_supprime_reste_chez_l_admin_jusqu_a_sa_decision() throws Exception {
    Long messageId = ComptesDeTest.premierId(ecrire(ARTISAN, artisan, "Propos vexants").body());
    signaler(CLIENT, client, messageId);
    supprimer(ARTISAN, artisan, messageId);
    String admin = comptes.connecterAdministrateur(email("msg.suppr.admin"));

    assertThat(lire(CLIENT, client).body()).doesNotContain("Propos vexants");
    assertThat(requetes.envoyer("GET", "/api/admin/messages/signales", null, admin).body())
        .contains("Propos vexants");
    moderer(admin, messageId, "classer");
    assertThat(contenuEnBase(messageId)).isEqualTo("Message supprime");
  }

  private HttpResponse<String> supprimer(String racine, String jeton, Long messageId)
      throws Exception {
    return requetes.envoyer("DELETE", chemin(racine) + "/" + messageId, null, jeton);
  }

  private String contenuEnBase(Long messageId) {
    return jdbcTemplate.queryForObject(
        "SELECT contenu FROM message_mission WHERE id = ?", String.class, messageId);
  }

  private HttpResponse<String> ecrire(String racine, String jeton, String texte) throws Exception {
    String corps = "{\"contenu\":\"" + texte + "\"}";
    return requetes.envoyer("POST", chemin(racine), corps, jeton);
  }

  private HttpResponse<String> lire(String racine, String jeton) throws Exception {
    return requetes.envoyer("GET", chemin(racine), null, jeton);
  }

  private HttpResponse<String> signaler(String racine, String jeton, Long messageId)
      throws Exception {
    String chemin = chemin(racine) + "/" + messageId + "/signalement";
    return requetes.envoyer("POST", chemin, null, jeton);
  }

  private HttpResponse<String> moderer(String admin, Long messageId, String action)
      throws Exception {
    String chemin = "/api/admin/messages/" + messageId + "/" + action;
    return requetes.envoyer("POST", chemin, null, admin);
  }

  private int journalises(String action, Long messageId) {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM journal_audit WHERE action = ? AND cible_id = ?",
        Integer.class,
        action,
        messageId);
  }

  private String chemin(String racine) {
    return racine + "/" + missionId + "/messages";
  }

  private static String email(String prefixe) {
    return prefixe + System.nanoTime() + "@exemple.fr";
  }
}
