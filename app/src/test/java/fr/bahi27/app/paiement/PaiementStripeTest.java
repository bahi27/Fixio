package fr.bahi27.app.paiement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.DemandePaiement;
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
  private int statut = 200;
  private PaiementStripe stripe;
  private final SignatureStripe signature = new SignatureStripe("whsec_test");

  @BeforeEach
  void demarrer() throws IOException {
    serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    serveur.createContext(
        "/",
        echange -> {
          String corps =
              new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
          recues.add(
              Map.of(
                  "chemin", echange.getRequestURI().getPath(),
                  "corps", corps,
                  "auth", String.valueOf(echange.getRequestHeaders().getFirst("Authorization")),
                  "cle", String.valueOf(echange.getRequestHeaders().getFirst("Idempotency-Key"))));
          byte[] reponse =
              "{\"id\":\"cs_test_1\",\"url\":\"https://checkout.stripe.test/c/1\"}"
                  .getBytes(StandardCharsets.UTF_8);
          echange.sendResponseHeaders(statut, reponse.length);
          echange.getResponseBody().write(reponse);
          echange.close();
        });
    serveur.start();
    URI api = URI.create("http://127.0.0.1:" + serveur.getAddress().getPort());
    stripe =
        new PaiementStripe(
            java.net.http.HttpClient.newHttpClient(),
            JsonMapper.builder().build(),
            new PaiementStripe.ConfigurationStripe(api, "sk_test_secret", Duration.ofSeconds(2)),
            signature,
            Clock.fixed(MAINTENANT, ZoneOffset.UTC));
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
        .contains("name%5D=Mission+n%C2%B0+4");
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
        {"id":"%s","type":"%s","data":{"object":{"id":"ch_1","payment_intent":"pi_1"}}}"""
        .formatted(id, type);
  }
}
