package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import fr.bahi27.app.paiement.SignatureStripe;
import fr.bahi27.app.planification.RepriseVersementsPlanifiee;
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
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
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
 * Versements aux artisans par HTTP en mode stripe, avec le vrai adaptateur face a un faux Stripe
 * local : comptes Express, lien d'inscription, transferts, annulations. Rien ne sort de la machine.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class VersementIntegrationTest {

  private static final String SECRET = "whsec_versement";
  private static final String SECRET_CONNECT = "whsec_versement_connect";
  private static final String CLIENT = "/api/clients/moi/missions";
  private static final String ARTISAN = "/api/artisans/moi/missions";
  private static final String COMPTE = "/api/artisans/moi/compte-versement";
  private static final List<String> APPELS_STRIPE = new CopyOnWriteArrayList<>();
  private static final AtomicInteger NUMERO = new AtomicInteger();
  private static volatile String capaciteTransferts = "active";
  private static volatile int statutTransferts = 200;
  private static final HttpServer FAUX_STRIPE = fauxStripe();

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @DynamicPropertySource
  static void stripe(DynamicPropertyRegistry proprietes) {
    proprietes.add("bahi27.paiement.mode", () -> "stripe");
    proprietes.add(
        "bahi27.stripe.api", () -> "http://127.0.0.1:" + FAUX_STRIPE.getAddress().getPort());
    proprietes.add("bahi27.stripe.cle-secrete", () -> "sk_test_versement");
    proprietes.add("bahi27.stripe.secret-webhook", () -> SECRET);
    proprietes.add("bahi27.stripe.secret-webhook-connect", () -> SECRET_CONNECT);
  }

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private RepriseVersementsPlanifiee reprise;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;
  private MissionsDeTest missions;
  private String client;
  private String artisan;
  private Long missionId;

  @BeforeEach
  void preparer() throws Exception {
    capaciteTransferts = "active";
    statutTransferts = 200;
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    missions = new MissionsDeTest(requetes);
    Long specialiteId = comptes.specialite(0);
    client = comptes.inscrireEtConnecter(email("vers.client"), "CLIENT");
    artisan = comptes.creerArtisan(email("vers.artisan"), specialiteId, true);
    Long demandeId =
        new DemandesDeTest(requetes, comptes)
            .creerEtPublier(client, specialiteId, "Fuite", "12 rue Cachee");
    missionId = missions.creer(client, artisan, demandeId);
  }

  @Test
  void parcours_complet_l_artisan_active_son_compte_puis_recoit_le_montant_moins_la_commission()
      throws Exception {
    assertThat(get(COMPTE, artisan).body())
        .isEqualTo("{\"enLigne\":true,\"etat\":null,\"etatLe\":null}");
    HttpResponse<String> lien = requetes.envoyer("POST", COMPTE, null, artisan);
    assertThat(lien.statusCode()).isEqualTo(201);
    assertThat(lien.body()).contains("https://connect.stripe.test/setup/");
    assertThat(appel("/v2/core/account_links")).contains("artisan/versements?retour=1");
    assertThat(appel("/v2/core/accounts"))
        .contains("\"contact_email\":\"vers.artisan", "\"stripe_transfers\":{\"requested\":true}")
        .doesNotContain("Legal", "siret", "telephone");

    assertThat(requetes.envoyer("POST", COMPTE + "/actualisation", null, artisan).body())
        .contains("\"etat\":\"ACTIF\"");
    payerEtTerminer();
    assertThat(get(CLIENT + "/" + missionId + "/paiement", client).body())
        .contains("\"compteArtisanActif\":true", "\"versement\":null");

    assertThat(confirmerFin().statusCode()).isEqualTo(200);

    long brut = montant();
    String versements = get("/api/artisans/moi/versements", artisan).body();
    assertThat(versements)
        .contains("\"statut\":\"EFFECTUE\"", "\"montantNetCentimes\":" + (brut - brut / 10))
        .contains("\"commissionCentimes\":" + brut / 10)
        .doesNotContain("tr_test", "acct_", "pi_", "paiementId");
    assertThat(appel("/v1/transfers"))
        .contains("transfert-" + transfertId(), "source_transaction=ch_pi_" + missionId);
    assertThat(get(CLIENT + "/" + missionId + "/paiement", client).body())
        .contains("\"versement\":\"EFFECTUE\"")
        .doesNotContain("commission", "acct_", "tr_test");
    assertThat(actions())
        .contains("COMPTE_VERSEMENT_CREE", "PAIEMENT_LIBERE", "VERSEMENT_EFFECTUE");
  }

  @Test
  void sans_compte_actif_les_fonds_attendent_et_partent_a_la_reprise_apres_l_activation()
      throws Exception {
    payerEtTerminer();
    assertThat(confirmerFin().statusCode()).isEqualTo(200);
    assertThat(get(ARTISAN + "/" + missionId + "/paiement", artisan).body())
        .contains("\"versement\":\"EN_ATTENTE_COMPTE\"", "\"compteArtisanActif\":false");
    String admin = comptes.connecterAdministrateur(email("vers.admin"));
    assertThat(get("/api/admin/versements?statut=EN_ATTENTE_COMPTE", admin).body())
        .contains("\"missionId\":" + missionId);

    capaciteTransferts = "pending";
    requetes.envoyer("POST", COMPTE, null, artisan);
    capaciteTransferts = "active";
    webhookConnect(compteMisAJour("evt_compte_" + missionId, compteExterne(), "active"));
    reprise.reprendre();

    assertThat(get("/api/artisans/moi/versements", artisan).body())
        .contains("\"statut\":\"EFFECTUE\"");
    assertThat(get("/api/admin/comptes-versement?etat=ACTIF", admin).body())
        .contains("\"compteExterne\":\"" + compteExterne() + "\"");
  }

  @Test
  void un_echec_se_relance_puis_l_administration_annule_le_versement_et_rembourse()
      throws Exception {
    activerCompte();
    payerEtTerminer();
    statutTransferts = 500;
    confirmerFin();
    String admin = comptes.connecterAdministrateur(email("vers.admin2"));
    assertThat(get("/api/admin/versements?statut=A_RELANCER", admin).body())
        .contains("\"tentatives\":1", "\"derniereErreur\":\"PrestataireIndisponibleException\"");
    String versement = "/api/admin/versements/" + transfertId();

    statutTransferts = 200;
    assertThat(requetes.envoyer("POST", versement + "/relance", null, admin).body())
        .contains("\"statut\":\"EFFECTUE\"");
    String remboursement = "/api/admin/paiements/" + paiementId() + "/remboursement";
    assertThat(requetes.envoyer("POST", remboursement, null, admin).statusCode()).isEqualTo(400);
    assertThat(requetes.envoyer("POST", versement + "/annulation", null, admin).body())
        .contains("\"statut\":\"ANNULE\"");
    assertThat(appel("/v1/transfers/tr_test")).contains("annulation-transfert-" + transfertId());
    assertThat(requetes.envoyer("POST", remboursement, null, admin).statusCode()).isEqualTo(200);
    assertThat(actions()).contains("VERSEMENT_ECHOUE", "VERSEMENT_RELANCE", "VERSEMENT_ANNULE");
    assertThat(actions()).contains("PAIEMENT_REMBOURSE");
  }

  @Test
  void les_webhooks_connect_sont_signes_dedoublonnes_et_appliques() throws Exception {
    activerCompte();
    capaciteTransferts = "restricted";
    String corps = compteMisAJour("evt_restreint_" + missionId, compteExterne(), "inactive");
    assertThat(webhook(corps, signer(SECRET_CONNECT, corps)).statusCode()).isEqualTo(204);
    assertThat(webhook(corps, signer(SECRET_CONNECT, corps)).statusCode()).isEqualTo(204);
    assertThat(webhook(corps, signer("whsec_autre", corps)).statusCode()).isEqualTo(400);
    assertThat(get(COMPTE, artisan).body()).contains("\"etat\":\"RESTREINT\"");

    activerCompte();
    payerEtTerminer();
    confirmerFin();
    String annule =
        """
        {"id":"evt_annule_%d","type":"transfer.reversed","data":{"object":{"id":"%s",
        "destination":"acct_x","reversed":true,"metadata":{}}}}"""
            .formatted(missionId, transfertExterne());
    assertThat(webhook(annule, signer(SECRET, annule)).statusCode()).isEqualTo(204);
    assertThat(get("/api/artisans/moi/versements", artisan).body())
        .contains("\"statut\":\"ANNULE\"");
  }

  @Test
  void un_artisan_ne_voit_ni_ne_declenche_le_versement_d_un_autre() throws Exception {
    activerCompte();
    payerEtTerminer();
    confirmerFin();
    String autre = comptes.creerArtisan(email("vers.autre"), comptes.specialite(0), true);
    String versement = "/api/admin/versements/" + transfertId();

    String detail = "/api/artisans/moi/versements/" + missionId;
    assertThat(get("/api/artisans/moi/versements", artisan).body())
        .contains(get(detail, artisan).body());
    assertThat(get(detail, autre).statusCode()).isEqualTo(404);
    assertThat(get(detail, autre).body()).doesNotContain("montant");
    assertThat(get(detail, client).statusCode()).isEqualTo(403);
    assertThat(get(detail, null).statusCode()).isEqualTo(401);
    assertThat(get("/api/artisans/moi/versements", autre).body()).contains("\"total\":0");
    assertThat(get(ARTISAN + "/" + missionId + "/paiement", autre).statusCode()).isEqualTo(404);
    assertThat(requetes.envoyer("POST", versement + "/relance", null, autre).statusCode())
        .isEqualTo(403);
    assertThat(requetes.envoyer("POST", versement + "/annulation", null, artisan).statusCode())
        .isEqualTo(403);
    assertThat(
            requetes
                .envoyer("POST", CLIENT + "/" + missionId + "/paiement/fin", null, autre)
                .statusCode())
        .isEqualTo(403);
    assertThat(get("/api/admin/versements", artisan).statusCode()).isEqualTo(403);
  }

  @Test
  void roles_profil_non_verifie_sans_jeton_introuvable_et_pagination() throws Exception {
    String nonVerifie =
        comptes.creerArtisan(email("vers.nonverifie"), comptes.specialite(0), false);
    String admin = comptes.connecterAdministrateur(email("vers.admin3"));
    assertThat(requetes.envoyer("POST", COMPTE, null, nonVerifie).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("POST", COMPTE, null, client).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("POST", COMPTE, null, null).statusCode()).isEqualTo(401);
    assertThat(get("/api/artisans/moi/versements?taille=51", artisan).statusCode()).isEqualTo(400);
    assertThat(get("/api/admin/versements?taille=51", admin).statusCode()).isEqualTo(400);
    assertThat(get("/api/admin/comptes-versement?taille=51", admin).statusCode()).isEqualTo(400);
    assertThat(get("/api/admin/versements?statut=PERDU", admin).statusCode()).isEqualTo(400);
    assertThat(get("/api/admin/comptes-versement?etat=FAUX", admin).statusCode()).isEqualTo(400);
    assertThat(
            requetes
                .envoyer("POST", "/api/admin/versements/999999/relance", null, admin)
                .statusCode())
        .isEqualTo(404);
    assertThat(
            requetes
                .envoyer("POST", "/api/admin/versements/999999/annulation", null, admin)
                .statusCode())
        .isEqualTo(404);
    assertThat(requetes.envoyer("POST", COMPTE + "/actualisation", null, artisan).body())
        .isEqualTo("{\"enLigne\":true,\"etat\":null,\"etatLe\":null}");
  }

  @Test
  void une_mission_sans_versement_repond_404() throws Exception {
    assertThat(get("/api/artisans/moi/versements/" + missionId, artisan).statusCode())
        .isEqualTo(404);
  }

  private void activerCompte() throws Exception {
    capaciteTransferts = "active";
    assertThat(requetes.envoyer("POST", COMPTE, null, artisan).statusCode()).isEqualTo(201);
    assertThat(requetes.envoyer("POST", COMPTE + "/actualisation", null, artisan).body())
        .contains("\"etat\":\"ACTIF\"");
  }

  private void payerEtTerminer() throws Exception {
    assertThat(
            requetes
                .envoyer("POST", CLIENT + "/" + missionId + "/paiement", null, client)
                .statusCode())
        .isEqualTo(201);
    String paye =
        """
        {"id":"evt_paye_%d","type":"checkout.session.completed","data":{"object":{"id":"cs_x",
        "status":"complete","payment_status":"paid","client_reference_id":"%d",
        "payment_intent":"pi_%d","amount_total":%d,"currency":"eur"}}}"""
            .formatted(missionId, paiementId(), missionId, montant());
    assertThat(webhook(paye, signer(SECRET, paye)).statusCode()).isEqualTo(204);
    Instant demain = Instant.now().plus(1, ChronoUnit.DAYS);
    assertThat(missions.planifier(artisan, missionId, demain).statusCode()).isEqualTo(200);
    assertThat(missions.agir(ARTISAN, artisan, missionId, "demarrage").statusCode()).isEqualTo(200);
    assertThat(missions.agir(ARTISAN, artisan, missionId, "fin").statusCode()).isEqualTo(200);
  }

  private HttpResponse<String> confirmerFin() throws Exception {
    return requetes.envoyer("POST", CLIENT + "/" + missionId + "/paiement/fin", null, client);
  }

  private HttpResponse<String> get(String chemin, String jeton) throws Exception {
    return requetes.envoyer("GET", chemin, null, jeton);
  }

  private String appel(String prefixe) {
    return APPELS_STRIPE.stream()
        .filter(appel -> appel.startsWith(prefixe + " ") || appel.startsWith(prefixe + "_"))
        .reduce((premier, dernier) -> dernier)
        .orElse("");
  }

  private Long paiementId() {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM paiement_mission WHERE mission_id = ?", Long.class, missionId);
  }

  private long montant() {
    return jdbcTemplate.queryForObject(
        "SELECT montant_centimes FROM paiement_mission WHERE mission_id = ?",
        Long.class,
        missionId);
  }

  private Long transfertId() {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM transfert_artisan WHERE mission_id = ?", Long.class, missionId);
  }

  private String transfertExterne() {
    return jdbcTemplate.queryForObject(
        "SELECT transfert_externe FROM transfert_artisan WHERE mission_id = ?",
        String.class,
        missionId);
  }

  private String compteExterne() {
    return jdbcTemplate.queryForObject(
        "SELECT c.compte_externe FROM compte_versement c"
            + " JOIN mission m ON true JOIN offre o ON o.id = m.offre_id"
            + " WHERE m.id = ? AND c.profil_artisan_id = o.artisan_id",
        String.class,
        missionId);
  }

  private List<String> actions() {
    return jdbcTemplate.queryForList("SELECT action FROM journal_audit", String.class);
  }

  private static String compteMisAJour(String evenementId, String compte, String capacite) {
    return """
        {"id":"%s","type":"account.updated","data":{"object":{"id":"%s",
        "details_submitted":true,"capabilities":{"transfers":"%s"}}}}"""
        .formatted(evenementId, compte, capacite);
  }

  private void webhookConnect(String corps) throws Exception {
    assertThat(webhook(corps, signer(SECRET_CONNECT, corps)).statusCode()).isEqualTo(204);
  }

  private static String signer(String secret, String corps) {
    return new SignatureStripe(secret).signerEntete(corps, Instant.now());
  }

  private HttpResponse<String> webhook(String corps, String signature) throws Exception {
    HttpRequest requete =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/paiements/webhook"))
            .header("Content-Type", "application/json")
            .header("Stripe-Signature", signature)
            .POST(HttpRequest.BodyPublishers.ofString(corps))
            .build();
    try (HttpClient http = HttpClient.newHttpClient()) {
      return http.send(requete, HttpResponse.BodyHandlers.ofString());
    }
  }

  private static HttpServer fauxStripe() {
    try {
      HttpServer serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      serveur.createContext("/", VersementIntegrationTest::repondre);
      serveur.start();
      return serveur;
    } catch (IOException impossible) {
      throw new UncheckedIOException(impossible);
    }
  }

  /** Note l'appel (chemin, cle, corps), puis rend une reponse selon le chemin. */
  private static void repondre(HttpExchange echange) throws IOException {
    String corps = new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    String chemin = echange.getRequestURI().getPath();
    String cle = echange.getRequestHeaders().getFirst("Idempotency-Key");
    APPELS_STRIPE.add(chemin + " " + cle + " " + corps);
    int statut = chemin.equals("/v1/transfers") ? statutTransferts : 200;
    byte[] octets = reponse(chemin).getBytes(StandardCharsets.UTF_8);
    echange.sendResponseHeaders(statut, octets.length);
    echange.getResponseBody().write(octets);
    echange.close();
  }

  private static String reponse(String chemin) {
    int numero = NUMERO.incrementAndGet();
    if (chemin.equals("/v2/core/accounts")) {
      return "{\"id\":\"acct_test_" + numero + "\",\"object\":\"v2.core.account\"}";
    }
    if (chemin.startsWith("/v2/core/accounts/")) {
      return """
          {"configuration":{"recipient":{"capabilities":{"stripe_balance":
          {"stripe_transfers":{"status":"%s"}}}}}}"""
          .formatted(capaciteTransferts);
    }
    if (chemin.startsWith("/v1/payment_intents/")) {
      return "{\"latest_charge\":\"ch_" + chemin.substring(chemin.lastIndexOf('/') + 1) + "\"}";
    }
    if (chemin.equals("/v1/transfers")) {
      return "{\"id\":\"tr_test_" + numero + "\"}";
    }
    return "{\"id\":\"x_"
        + numero
        + "\",\"url\":\"https://connect.stripe.test/setup/"
        + numero
        + "\"}";
  }

  private static String email(String prefixe) {
    return prefixe + System.nanoTime() + "@exemple.fr";
  }
}
