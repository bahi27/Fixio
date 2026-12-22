package fr.bahi27.app.paiement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.DemandeTransfert;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import fr.bahi27.domain.payment.SessionPaiement;
import fr.bahi27.domain.payment.TypeEvenementPaiement;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** L'adaptateur contre un faux Stripe local : rien ne sort de la machine. */
class PaiementStripeTest {

  private static final Instant MAINTENANT = Instant.parse("2030-01-01T10:00:00Z");

  private final List<Map<String, String>> recues = new CopyOnWriteArrayList<>();
  private HttpServer serveur;
  private final Map<String, String> reponses = new ConcurrentHashMap<>();
  private int statut = 200;
  private PaiementStripe stripe;
  private final SignatureStripe signature = new SignatureStripe("whsec_test");

  @BeforeEach
  void demarrer() throws IOException {
    serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    serveur.createContext("/", this::repondre);
    serveur.start();
    URI api = URI.create("http://127.0.0.1:" + serveur.getAddress().getPort());
    stripe =
        new PaiementStripe(
            java.net.http.HttpClient.newHttpClient(),
            JsonMapper.builder().build(),
            new PaiementStripe.ConfigurationStripe(
                api, "sk_test_secret", Duration.ofSeconds(2), "Essai"),
            List.of(new SignatureStripe("whsec_connect"), signature),
            Clock.fixed(MAINTENANT, ZoneOffset.UTC));
  }

  /** Note l'appel, puis rend la reponse prevue pour son chemin. */
  private void repondre(HttpExchange echange) throws IOException {
    String chemin = echange.getRequestURI().getPath();
    recues.add(
        Map.of(
            "chemin", chemin,
            "corps", new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8),
            "auth", String.valueOf(echange.getRequestHeaders().getFirst("Authorization")),
            "cle", String.valueOf(echange.getRequestHeaders().getFirst("Idempotency-Key")),
            "methode", echange.getRequestMethod()));
    byte[] reponse =
        reponses
            .getOrDefault(
                chemin, "{\"id\":\"cs_test_1\",\"url\":\"https://checkout.stripe.test/c/1\"}")
            .getBytes(StandardCharsets.UTF_8);
    echange.sendResponseHeaders(statut, reponse.length);
    echange.getResponseBody().write(reponse);
    echange.close();
  }

  @AfterEach
  void arreter() {
    serveur.stop(0);
  }

  @Test
  void ouvrir_cree_une_session_checkout_hebergee_avec_notre_reference() {
    SessionPaiement session =
        stripe.ouvrir(
            new DemandePaiement(7L, 12_000, "Mission n° 4", "https://site/retour", "https://site"));

    assertThat(session)
        .isEqualTo(new SessionPaiement("cs_test_1", "https://checkout.stripe.test/c/1", false));
    Map<String, String> appel = recues.getFirst();
    assertThat(appel.get("chemin")).isEqualTo("/v1/checkout/sessions");
    assertThat(appel.get("auth")).isEqualTo("Bearer sk_test_secret");
    assertThat(appel.get("corps"))
        .contains("mode=payment", "client_reference_id=7", "unit_amount%5D=12000")
        .contains("currency%5D=eur", "success_url=https%3A%2F%2Fsite%2Fretour")
        .contains("name%5D=Essai+%3A+Mission+n%C2%B0+4");
  }

  @Test
  void rembourser_porte_la_cle_d_idempotence_et_un_refus_est_une_panne() {
    stripe.rembourser("pi_1", 12_000, "remboursement-7");
    assertThat(recues.getFirst().get("chemin")).isEqualTo("/v1/refunds");
    assertThat(recues.getFirst().get("cle")).isEqualTo("remboursement-7");
    assertThat(recues.getFirst().get("corps")).isEqualTo("payment_intent=pi_1&amount=12000");

    statut = 402;
    assertThatThrownBy(() -> stripe.rembourser("pi_1", 12_000, "remboursement-7"))
        .isInstanceOf(PrestataireIndisponibleException.class)
        .hasMessageNotContaining("sk_test");
    serveur.stop(0);
    assertThatThrownBy(() -> stripe.rembourser("pi_1", 12_000, "remboursement-7"))
        .isInstanceOf(PrestataireIndisponibleException.class);
  }

  @Test
  void les_evenements_signes_sont_traduits_et_les_autres_ignores() {
    assertThat(lire(session("evt_1", "paid", "7")))
        .isEqualTo(new EvenementPaiement("evt_1", TypeEvenementPaiement.PAYE, 7L, "pi_1"));
    assertThat(lire(session("evt_2", "unpaid", "7")).type())
        .isEqualTo(TypeEvenementPaiement.IGNORE);
    assertThat(lire(session("evt_3", "paid", "abc")).type())
        .isEqualTo(TypeEvenementPaiement.IGNORE);
    assertThat(lire(charge("evt_4", "charge.refunded")))
        .isEqualTo(new EvenementPaiement("evt_4", TypeEvenementPaiement.REMBOURSE, null, "pi_1"));
    assertThat(lire(charge("evt_5", "charge.dispute.created")).type())
        .isEqualTo(TypeEvenementPaiement.LITIGE);
    assertThat(lire(charge("evt_6", "customer.created")).type())
        .isEqualTo(TypeEvenementPaiement.IGNORE);
  }

  @Test
  void un_evenement_mal_signe_ou_illisible_est_refuse() {
    String corps = charge("evt_1", "charge.refunded");
    assertThatThrownBy(() -> stripe.lireEvenement(corps, "t=1,v1=00"))
        .isInstanceOf(RegleMetierException.class);
    assertThatThrownBy(() -> lire("pas du json")).isInstanceOf(RegleMetierException.class);
    assertThatThrownBy(() -> lire("{\"type\":\"charge.refunded\"}"))
        .isInstanceOf(RegleMetierException.class);
  }

  @Test
  void le_compte_express_est_cree_sans_aucune_donnee_personnelle_avec_sa_cle() {
    reponses.put("/v1/accounts", "{\"id\":\"acct_1\"}");

    assertThat(stripe.creerCompteVersement(9L, "compte-versement-9")).isEqualTo("acct_1");

    Map<String, String> appel = recues.getFirst();
    assertThat(appel.get("cle")).isEqualTo("compte-versement-9");
    assertThat(appel.get("corps"))
        .isEqualTo(
            "type=express&country=FR&capabilities%5Btransfers%5D%5Brequested%5D=true"
                + "&metadata%5Bprofil_artisan_id%5D=9");
  }

  @Test
  void le_lien_d_activation_renvoie_vers_nos_pages_de_retour() {
    reponses.put("/v1/account_links", "{\"url\":\"https://connect.stripe.test/setup/1\"}");

    assertThat(stripe.lienActivation("acct_1", "https://site/retour", "https://site/encore"))
        .isEqualTo("https://connect.stripe.test/setup/1");

    assertThat(recues.getFirst().get("corps"))
        .contains("account=acct_1", "type=account_onboarding")
        .contains("return_url=https%3A%2F%2Fsite%2Fretour")
        .contains("refresh_url=https%3A%2F%2Fsite%2Fencore");
  }

  @Test
  void l_etat_du_compte_est_relu_chez_stripe() {
    reponses.put("/v1/accounts/acct_1", "{\"capabilities\":{\"transfers\":\"active\"}}");
    reponses.put("/v1/accounts/acct_2", "{\"details_submitted\":true}");
    reponses.put("/v1/accounts/acct_3", "{\"details_submitted\":false}");

    assertThat(stripe.etatCompte("acct_1")).isEqualTo(EtatCompteVersement.ACTIF);
    assertThat(stripe.etatCompte("acct_2")).isEqualTo(EtatCompteVersement.RESTREINT);
    assertThat(stripe.etatCompte("acct_3")).isEqualTo(EtatCompteVersement.EN_ATTENTE);
    assertThat(recues.getFirst().get("methode")).isEqualTo("GET");
  }

  @Test
  void le_transfert_cite_la_charge_d_origine_et_porte_sa_cle() {
    reponses.put("/v1/payment_intents/pi_1", "{\"latest_charge\":\"ch_9\"}");
    reponses.put("/v1/transfers", "{\"id\":\"tr_1\"}");

    String transfert =
        stripe.transferer(new DemandeTransfert(5L, 4L, "acct_1", "pi_1", 10_800), "transfert-5");

    assertThat(transfert).isEqualTo("tr_1");
    assertThat(recues.get(1).get("chemin")).isEqualTo("/v1/transfers");
    assertThat(recues.get(1).get("cle")).isEqualTo("transfert-5");
    assertThat(recues.get(1).get("corps"))
        .isEqualTo(
            "amount=10800&currency=eur&destination=acct_1&source_transaction=ch_9"
                + "&transfer_group=mission-4&metadata%5Btransfert_id%5D=5"
                + "&metadata%5Bmission_id%5D=4");
  }

  @Test
  void sans_charge_d_origine_aucun_transfert_n_est_tente() {
    reponses.put("/v1/payment_intents/pi_1", "{\"latest_charge\":null}");

    assertThatThrownBy(
            () -> stripe.transferer(new DemandeTransfert(5L, 4L, "acct_1", "pi_1", 100), "t-5"))
        .isInstanceOf(PrestataireIndisponibleException.class);
    assertThat(recues).hasSize(1);
  }

  @Test
  void l_annulation_vise_le_transfert_et_une_reference_douteuse_n_est_jamais_envoyee() {
    stripe.annulerTransfert("tr_1", 10_800, "annulation-transfert-5");

    assertThat(recues.getFirst().get("chemin")).isEqualTo("/v1/transfers/tr_1/reversals");
    assertThat(recues.getFirst().get("corps")).isEqualTo("amount=10800");
    assertThat(recues.getFirst().get("cle")).isEqualTo("annulation-transfert-5");
    assertThatThrownBy(() -> stripe.annulerTransfert("../v1/refunds", 1, "c"))
        .isInstanceOf(PrestataireIndisponibleException.class);
    assertThatThrownBy(() -> stripe.etatCompte(null))
        .isInstanceOf(PrestataireIndisponibleException.class);
    assertThat(recues).hasSize(1);
  }

  @Test
  void les_evenements_connect_sont_traduits_et_le_second_secret_est_accepte() {
    String compte =
        """
        {"id":"evt_c","type":"account.updated","data":{"object":{"id":"acct_1",
        "details_submitted":true,"capabilities":{"transfers":"active"}}}}""";
    SignatureStripe connect = new SignatureStripe("whsec_connect");

    EvenementPaiement lu = stripe.lireEvenement(compte, connect.signerEntete(compte, MAINTENANT));

    assertThat(lu.type()).isEqualTo(TypeEvenementPaiement.COMPTE_MIS_A_JOUR);
    assertThat(lu.connect())
        .isEqualTo(new EvenementPaiement.Connect("acct_1", EtatCompteVersement.ACTIF, null, null));
    assertThatThrownBy(
            () ->
                stripe.lireEvenement(
                    compte, new SignatureStripe("whsec_autre").signerEntete(compte, MAINTENANT)))
        .isInstanceOf(RegleMetierException.class);
  }

  @Test
  void les_transferts_et_tous_les_litiges_sont_traduits() {
    assertThat(lire(transfert("evt_t1", "transfer.created", "\"7\"")).connect())
        .isEqualTo(new EvenementPaiement.Connect("acct_1", null, "tr_1", 7L));
    assertThat(lire(transfert("evt_t2", "transfer.reversed", "\"x\"")))
        .isEqualTo(
            new EvenementPaiement(
                "evt_t2",
                TypeEvenementPaiement.TRANSFERT_ANNULE,
                null,
                null,
                new EvenementPaiement.Connect("acct_1", null, "tr_1", null)));
    assertThat(lire(transfert("evt_t3", "transfer.updated", "null")).type())
        .isEqualTo(TypeEvenementPaiement.IGNORE);
    assertThat(lire(charge("evt_d", "charge.dispute.closed")))
        .isEqualTo(new EvenementPaiement("evt_d", TypeEvenementPaiement.LITIGE, null, "pi_1"));
  }

  @Test
  void un_remboursement_ou_une_annulation_partiels_ne_changent_aucun_etat() {
    String remboursement = charge("evt_p1", "charge.refunded").replace("true", "false");
    assertThat(lire(remboursement).type()).isEqualTo(TypeEvenementPaiement.IGNORE);
    String annulation = transfert("evt_p2", "transfer.reversed", "\"7\"").replace("true", "false");
    assertThat(lire(annulation).type()).isEqualTo(TypeEvenementPaiement.IGNORE);
  }

  @Test
  void une_cle_live_est_reconnue() {
    assertThat(PaiementConfiguration.estLive("sk_live_x")).isTrue();
    assertThat(PaiementConfiguration.estLive("rk_live_x")).isTrue();
    assertThat(PaiementConfiguration.estLive("sk_test_x")).isFalse();
  }

  private EvenementPaiement lire(String corps) {
    return stripe.lireEvenement(corps, signature.signerEntete(corps, MAINTENANT));
  }

  private static String session(String id, String etat, String reference) {
    return """
        {"id":"%s","type":"checkout.session.completed","data":{"object":{"id":"cs_1",
        "payment_status":"%s","client_reference_id":"%s","payment_intent":"pi_1"}}}"""
        .formatted(id, etat, reference);
  }

  private static String charge(String id, String type) {
    return """
        {"id":"%s","type":"%s","data":{"object":{"id":"ch_1","payment_intent":"pi_1",
        "refunded":true}}}"""
        .formatted(id, type);
  }

  private static String transfert(String id, String type, String reference) {
    return """
        {"id":"%s","type":"%s","data":{"object":{"id":"tr_1","destination":"acct_1",
        "reversed":true,"metadata":{"transfert_id":%s}}}}"""
        .formatted(id, type, reference);
  }
}
