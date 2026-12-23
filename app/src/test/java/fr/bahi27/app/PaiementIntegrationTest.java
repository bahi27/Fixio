package fr.bahi27.app;

import static fr.bahi27.app.support.MissionsDeTest.ARTISAN;
import static fr.bahi27.app.support.MissionsDeTest.CLIENT;
import static fr.bahi27.app.support.MissionsDeTest.dans;
import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import fr.bahi27.app.paiement.SignatureStripe;
import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.MissionsDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Paiement par HTTP en mode stripe, avec le vrai adaptateur face a un faux Stripe local : les cles
 * sont des cles de test inventees et rien ne sort de la machine.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class PaiementIntegrationTest {

  private static final String SECRET = "whsec_integration";
  private static final String SIGNER = "signer au moment de l'envoi";
  private static final List<String> APPELS_STRIPE = new CopyOnWriteArrayList<>();
  private static volatile int statutStripe = 200;
  private static volatile String sessionRelue = "{\"id\":\"cs_test_1\",\"status\":\"open\"}";
  private static final HttpServer FAUX_STRIPE = fauxStripe();

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @DynamicPropertySource
  static void stripe(DynamicPropertyRegistry proprietes) {
    proprietes.add("bahi27.paiement.mode", () -> "stripe");
    proprietes.add(
        "bahi27.stripe.api", () -> "http://127.0.0.1:" + FAUX_STRIPE.getAddress().getPort());
    proprietes.add("bahi27.stripe.cle-secrete", () -> "sk_test_integration");
    proprietes.add("bahi27.stripe.secret-webhook", () -> SECRET);
  }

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
    statutStripe = 200;
    sessionRelue = "{\"id\":\"cs_test_1\",\"status\":\"open\",\"url\":\"https://x\"}";
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    missions = new MissionsDeTest(requetes);
    Long specialiteId = comptes.specialite(0);
    client =
        comptes.inscrireEtConnecter(
            email("pay.client"), "CLIENT", "Clientissime", "Lea", "0600000031");
    artisan =
        comptes.creerArtisan(
            email("pay.artisan"), specialiteId, true, "Legalissime", "Hortense", "0600000032");
    Long demandeId =
        new DemandesDeTest(requetes, comptes)
            .creerEtPublier(client, specialiteId, "Fuite", "12 rue Cachee");
    missionId = missions.creer(client, artisan, demandeId);
  }

  @Test
  void le_paiement_ouvre_une_page_stripe_et_le_demarrage_attend_le_paiement() throws Exception {
    assertThat(lire(CLIENT, client).body())
        .isEqualTo(
            "{\"enLigne\":true,\"paiement\":null,\"versement\":null,\"compteArtisanActif\":false}");
    HttpResponse<String> ouvert = payer(client);
    assertThat(ouvert.statusCode()).isEqualTo(201);
    assertThat(ouvert.body()).contains("https://checkout.stripe.test/", "\"payee\":false");
    assertThat(lire(CLIENT, client).body()).contains("\"statut\":\"EN_ATTENTE\"");
    planifier();
    assertThat(missions.agir(ARTISAN, artisan, missionId, "demarrage").statusCode()).isEqualTo(400);
  }

  @Test
  void apres_le_paiement_l_artisan_travaille_et_le_client_libere_l_argent() throws Exception {
    payerEtConfirmer();
    String vuParLArtisan = lire(ARTISAN, artisan).body();
    assertThat(vuParLArtisan).contains("\"statut\":\"PAYE\"", "\"montantCentimes\":");
    assertThat(vuParLArtisan).doesNotContain("cs_test", "pi_", "Lea", "clientId", "@");
    planifier();
    terminer();

    HttpResponse<String> libere = requetes.envoyer("POST", chemin(CLIENT) + "/fin", null, client);

    assertThat(libere.statusCode()).isEqualTo(200);
    assertThat(libere.body()).contains("\"statut\":\"LIBERE\"");
    assertThat(requetes.envoyer("GET", "/api/artisans/moi/paiements", null, artisan).body())
        .contains("\"missionId\":" + missionId, "\"statut\":\"LIBERE\"");
  }

  @Test
  void un_webhook_faux_ancien_ou_sans_signature_est_refuse_et_un_rejeu_est_sans_effet()
      throws Exception {
    payer(client);
    String corps = sessionPayee("evt_rejeu_" + missionId);
    assertThat(webhook(corps, "t=1,v1=00").statusCode()).isEqualTo(400);
    String ancien =
        new SignatureStripe(SECRET).signerEntete(corps, Instant.now().minusSeconds(600));
    assertThat(webhook(corps, ancien).statusCode()).isEqualTo(400);
    assertThat(webhook(corps, null).statusCode()).isEqualTo(400);
    assertThat(
            webhook(corps, new SignatureStripe("whsec_autre").signerEntete(corps, Instant.now()))
                .statusCode())
        .isEqualTo(400);
    assertThat(lire(CLIENT, client).body()).contains("\"statut\":\"EN_ATTENTE\"");

    assertThat(webhook(corps, SIGNER).statusCode()).isEqualTo(204);
    assertThat(webhook(corps, SIGNER).statusCode()).isEqualTo(204);

    assertThat(
            compter(
                "SELECT count(*) FROM evenement_paiement WHERE id = ?", "evt_rejeu_" + missionId))
        .isEqualTo(1);
    assertThat(lire(CLIENT, client).body()).contains("\"statut\":\"PAYE\"");
    assertThat(
            webhook("{\"id\":\"evt_x_" + missionId + "\",\"type\":\"customer.created\"}", SIGNER)
                .statusCode())
        .isEqualTo(204);
  }

  @Test
  void une_annulation_rembourse_chez_stripe_avec_une_cle_d_idempotence() throws Exception {
    payerEtConfirmer();
    Long paiementId = paiementId();

    assertThat(missions.agir(CLIENT, client, missionId, "annulation").statusCode()).isEqualTo(200);

    assertThat(APPELS_STRIPE)
        .contains("/v1/refunds remboursement-" + paiementId + " payment_intent=pi_" + missionId);
    assertThat(lire(CLIENT, client).body()).contains("\"statut\":\"REMBOURSE\"");
    assertThat(payer(client).statusCode()).isEqualTo(400);
  }

  @Test
  void un_litige_bloque_le_client_et_l_administration_tranche_avec_journal() throws Exception {
    payerEtConfirmer();
    Long paiementId = paiementId();
    webhook(charge("evt_litige_" + missionId, "charge.dispute.created"), SIGNER);
    planifier();
    terminer();
    assertThat(requetes.envoyer("POST", chemin(CLIENT) + "/fin", null, client).statusCode())
        .isEqualTo(400);
    String admin = comptes.connecterAdministrateur(email("pay.admin"));
    assertThat(requetes.envoyer("GET", "/api/admin/paiements?litige=true", null, admin).body())
        .contains("{\"id\":" + paiementId + ",", "\"paiementExterne\":\"pi_" + missionId + "\"");
    String liberation = "/api/admin/paiements/" + paiementId + "/liberation";
    assertThat(requetes.envoyer("POST", liberation, null, admin).statusCode()).isEqualTo(200);
    String remboursement = "/api/admin/paiements/" + paiementId + "/remboursement";
    assertThat(lire(CLIENT, client).body()).contains("\"versement\":\"EN_ATTENTE_COMPTE\"");
    assertThat(requetes.envoyer("POST", remboursement, null, admin).statusCode()).isEqualTo(200);
    assertThat(lire(CLIENT, client).body()).contains("\"versement\":\"ANNULE\"");
    assertThat(requetes.envoyer("POST", remboursement, null, admin).statusCode()).isEqualTo(400);
    assertThat(
            requetes
                .envoyer("POST", "/api/admin/paiements/999999/liberation", null, admin)
                .statusCode())
        .isEqualTo(404);
    assertThat(
            requetes.envoyer("GET", "/api/admin/paiements?statut=PERDU", null, admin).statusCode())
        .isEqualTo(400);
    assertThat(
            compter(
                "SELECT count(*) FROM journal_audit WHERE action = 'PAIEMENT_LIBERE' AND cible_id = ?",
                paiementId))
        .isEqualTo(1);
  }

  @Test
  void stripe_en_panne_donne_503_et_l_administration_relance_le_remboursement() throws Exception {
    statutStripe = 500;
    assertThat(payer(client).statusCode()).isEqualTo(503);
    statutStripe = 200;
    payerEtConfirmer();
    statutStripe = 500;
    assertThat(missions.agir(CLIENT, client, missionId, "annulation").statusCode()).isEqualTo(200);
    assertThat(lire(CLIENT, client).body()).contains("\"statut\":\"PAYE\"");

    String admin = comptes.connecterAdministrateur(email("pay.admin2"));
    String remboursement = "/api/admin/paiements/" + paiementId() + "/remboursement";
    assertThat(requetes.envoyer("POST", remboursement, null, admin).statusCode()).isEqualTo(503);
    statutStripe = 200;
    HttpResponse<String> rembourse = requetes.envoyer("POST", remboursement, null, admin);
    assertThat(rembourse.statusCode()).isEqualTo(200);
    assertThat(rembourse.body()).contains("\"statut\":\"REMBOURSE\"");
  }

  @Test
  void autrui_mauvais_role_sans_jeton_et_pagination() throws Exception {
    String intrus = comptes.inscrireEtConnecter(email("pay.intrus"), "CLIENT");
    String autreArtisan = comptes.creerArtisan(email("pay.autre"), comptes.specialite(0), true);
    assertThat(lire(CLIENT, intrus).statusCode()).isEqualTo(404);
    assertThat(payer(intrus).statusCode()).isEqualTo(404);
    assertThat(lire(ARTISAN, autreArtisan).statusCode()).isEqualTo(404);
    assertThat(payer(artisan).statusCode()).isEqualTo(403);
    assertThat(payer(null).statusCode()).isEqualTo(401);
    assertThat(requetes.envoyer("GET", "/api/admin/paiements", null, client).statusCode())
        .isEqualTo(403);
    assertThat(
            requetes
                .envoyer("GET", "/api/artisans/moi/paiements?taille=51", null, artisan)
                .statusCode())
        .isEqualTo(400);
    assertThat(requetes.envoyer("POST", chemin(CLIENT) + "/fin", null, client).statusCode())
        .isEqualTo(400);
  }

  @Test
  void l_administration_lit_un_paiement_par_son_numero() throws Exception {
    payerEtConfirmer();
    String admin = comptes.connecterAdministrateur(email("pay.detail"));
    String racine = "/api/admin/paiements";
    String liste = requetes.envoyer("GET", racine, null, admin).body();
    String chemin = racine + "/" + ComptesDeTest.premierId(liste);

    HttpResponse<String> detail = requetes.envoyer("GET", chemin, null, admin);

    assertThat(detail.statusCode()).isEqualTo(200);
    assertThat(liste).contains(detail.body());
    assertThat(requetes.envoyer("GET", racine + "/999999", null, admin).statusCode())
        .isEqualTo(404);
    assertThat(requetes.envoyer("GET", chemin, null, client).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", chemin, null, artisan).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", chemin, null, null).statusCode()).isEqualTo(401);
  }

  @Test
  void au_retour_le_serveur_relit_la_session_et_confirme_sans_attendre_le_webhook()
      throws Exception {
    assertThat(payer(client).statusCode()).isEqualTo(201);
    sessionRelue = session("pi_retour");
    String verification = chemin(CLIENT) + "/verification";

    HttpResponse<String> verifie = requetes.envoyer("POST", verification, null, client);

    assertThat(verifie.statusCode()).isEqualTo(200);
    assertThat(verifie.body()).contains("\"statut\":\"PAYE\"").doesNotContain("pi_retour");
    assertThat(webhook(sessionPayee("evt_apres", "pi_retour"), SIGNER).statusCode()).isEqualTo(204);
    assertThat(compter("SELECT count(*) FROM paiement_en_trop WHERE paiement_id = ?", paiementId()))
        .isZero();
    String intrus = comptes.inscrireEtConnecter(email("pay.verif"), "CLIENT");
    assertThat(requetes.envoyer("POST", verification, null, intrus).statusCode()).isEqualTo(404);
    assertThat(requetes.envoyer("POST", verification, null, artisan).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("POST", verification, null, null).statusCode()).isEqualTo(401);
  }

  @Test
  void un_second_paiement_est_rembourse_et_l_administration_le_voit_et_relance() throws Exception {
    payerEtConfirmer();
    statutStripe = 500;
    assertThat(webhook(sessionPayee("evt_double", "pi_double"), SIGNER).statusCode())
        .isEqualTo(204);
    String admin = comptes.connecterAdministrateur(email("pay.entrop"));
    String racine = "/api/admin/paiements/en-trop";
    String liste = requetes.envoyer("GET", racine, null, admin).body();
    assertThat(liste).contains("\"motif\":\"SECOND_PAIEMENT\"", "\"statut\":\"A_REMBOURSER\"");
    String relance = racine + "/" + ComptesDeTest.premierId(liste) + "/remboursement";
    assertThat(requetes.envoyer("POST", relance, null, admin).statusCode()).isEqualTo(503);

    statutStripe = 200;
    HttpResponse<String> rendu = requetes.envoyer("POST", relance, null, admin);

    assertThat(rendu.statusCode()).isEqualTo(200);
    assertThat(rendu.body()).contains("\"statut\":\"REMBOURSE\"", "\"tentatives\":3");
    assertThat(APPELS_STRIPE).anyMatch(appel -> appel.contains("payment_intent=pi_double"));
    assertThat(lire(CLIENT, client).body()).contains("\"statut\":\"PAYE\"");
    assertThat(requetes.envoyer("POST", racine + "/999999/remboursement", null, admin).statusCode())
        .isEqualTo(404);
    assertThat(requetes.envoyer("GET", racine, null, client).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", racine, null, null).statusCode()).isEqualTo(401);
    assertThat(requetes.envoyer("GET", racine + "?taille=51", null, admin).statusCode())
        .isEqualTo(400);
  }

  private void payerEtConfirmer() throws Exception {
    assertThat(payer(client).statusCode()).isEqualTo(201);
    assertThat(webhook(sessionPayee("evt_ok_" + missionId), SIGNER).statusCode()).isEqualTo(204);
  }

  private void planifier() throws Exception {
    assertThat(missions.planifier(artisan, missionId, dans(1)).statusCode()).isEqualTo(200);
  }

  private void terminer() throws Exception {
    assertThat(missions.agir(ARTISAN, artisan, missionId, "demarrage").statusCode()).isEqualTo(200);
    assertThat(missions.agir(ARTISAN, artisan, missionId, "fin").statusCode()).isEqualTo(200);
  }

  private HttpResponse<String> payer(String jeton) throws Exception {
    return requetes.envoyer("POST", chemin(CLIENT), null, jeton);
  }

  private HttpResponse<String> lire(String racine, String jeton) throws Exception {
    return requetes.envoyer("GET", chemin(racine), null, jeton);
  }

  private String chemin(String racine) {
    return racine + "/" + missionId + "/paiement";
  }

  private Long paiementId() {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM paiement_mission WHERE mission_id = ?", Long.class, missionId);
  }

  private int compter(String requete, Object parametre) {
    return jdbcTemplate.queryForObject(requete, Integer.class, parametre);
  }

  private String sessionPayee(String evenementId) {
    return sessionPayee(evenementId, "pi_" + missionId);
  }

  private String sessionPayee(String evenementId, String paiementExterne) {
    return """
        {"id":"%s","type":"checkout.session.completed","data":{"object":%s}}"""
        .formatted(evenementId, session(paiementExterne));
  }

  /** Session Checkout payee du prix de la mission, telle que Stripe la decrit. */
  private String session(String paiementExterne) {
    return """
        {"id":"cs_x","status":"complete","payment_status":"paid","client_reference_id":"%d",
        "payment_intent":"%s","amount_total":%d,"currency":"eur"}"""
        .formatted(paiementId(), paiementExterne, montant());
  }

  private long montant() {
    return jdbcTemplate.queryForObject(
        "SELECT montant_centimes FROM paiement_mission WHERE mission_id = ?",
        Long.class,
        missionId);
  }

  private String charge(String evenementId, String type) {
    return """
        {"id":"%s","type":"%s","data":{"object":{"id":"ch_x","payment_intent":"pi_%d"}}}"""
        .formatted(evenementId, type, missionId);
  }

  /** Signature calculee au moment de l'envoi, avec le bon secret. */
  private HttpResponse<String> webhook(String corps, String signature) throws Exception {
    String entete =
        SIGNER.equals(signature)
            ? new SignatureStripe(SECRET).signerEntete(corps, Instant.now())
            : signature;
    HttpRequest.Builder requete =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/paiements/webhook"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(corps));
    if (entete != null) {
      requete.header("Stripe-Signature", entete);
    }
    try (HttpClient http = HttpClient.newHttpClient()) {
      return http.send(requete.build(), HttpResponse.BodyHandlers.ofString());
    }
  }

  private static HttpServer fauxStripe() {
    try {
      HttpServer serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      serveur.createContext(
          "/",
          echange -> {
            String corps =
                new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String chemin = echange.getRequestURI().getPath();
            String cle = echange.getRequestHeaders().getFirst("Idempotency-Key");
            String premierChamp = corps.split("&")[0];
            APPELS_STRIPE.add(chemin + " " + cle + " " + premierChamp);
            String reponse =
                "GET".equals(echange.getRequestMethod())
                    ? sessionRelue
                    : "{\"id\":\"cs_test_"
                        + APPELS_STRIPE.size()
                        + "\",\"url\":\"https://checkout.stripe.test/"
                        + APPELS_STRIPE.size()
                        + "\"}";
            byte[] octets = reponse.getBytes(StandardCharsets.UTF_8);
            echange.sendResponseHeaders(statutStripe, octets.length);
            echange.getResponseBody().write(octets);
            echange.close();
          });
      serveur.start();
      return serveur;
    } catch (IOException impossible) {
      throw new UncheckedIOException(impossible);
    }
  }

  private static String email(String prefixe) {
    return prefixe + System.nanoTime() + "@exemple.fr";
  }
}
