package fr.bahi27.app.paiement;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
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
import tools.jackson.databind.json.JsonMapper;

/** Faux Stripe local : note chaque appel et rend la reponse prevue pour son chemin. */
final class FauxServeurStripe {

  static final Instant MAINTENANT = Instant.parse("2030-01-01T10:00:00Z");

  final List<Map<String, String>> recues = new CopyOnWriteArrayList<>();
  final Map<String, String> reponses = new ConcurrentHashMap<>();
  int statut = 200;
  private final HttpServer serveur;

  FauxServeurStripe() throws IOException {
    serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    serveur.createContext("/", this::repondre);
    serveur.start();
  }

  PaiementStripe adaptateur(SignatureStripe... signatures) {
    URI api = URI.create("http://127.0.0.1:" + serveur.getAddress().getPort());
    return new PaiementStripe(
        java.net.http.HttpClient.newHttpClient(),
        JsonMapper.builder().build(),
        new PaiementStripe.ConfigurationStripe(
            api, "sk_test_secret", Duration.ofSeconds(2), "Essai"),
        List.of(signatures),
        Clock.fixed(MAINTENANT, ZoneOffset.UTC));
  }

  private void repondre(HttpExchange echange) throws IOException {
    String chemin = echange.getRequestURI().getPath();
    recues.add(
        Map.of(
            "chemin", chemin,
            "requete", String.valueOf(echange.getRequestURI().getRawQuery()),
            "corps", new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8),
            "auth", String.valueOf(echange.getRequestHeaders().getFirst("Authorization")),
            "version", String.valueOf(echange.getRequestHeaders().getFirst("Stripe-Version")),
            "type", String.valueOf(echange.getRequestHeaders().getFirst("Content-Type")),
            "cle", String.valueOf(echange.getRequestHeaders().getFirst("Idempotency-Key")),
            "methode", echange.getRequestMethod()));
    byte[] reponse =
        reponses
            .getOrDefault(
                chemin, "{\"id\":\"cs_test_1\",\"url\":\"https://checkout.stripe.test/c/1\"}")
            .getBytes(StandardCharsets.UTF_8);
    echange.getResponseHeaders().add("Request-Id", "req_test_1");
    echange.sendResponseHeaders(statut, reponse.length);
    echange.getResponseBody().write(reponse);
    echange.close();
  }

  void arreter() {
    serveur.stop(0);
  }
}
