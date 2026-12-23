package fr.bahi27.app.paiement;

import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Appels HTTP a Stripe : formulaire pour l'API v1, JSON pour l'API v2, la meme version d'API sur
 * chaque appel. Un refus est journalise par son type, son code, son parametre et l'identifiant de
 * requete, jamais par la cle ni par le message, qui peut citer des donnees personnelles.
 */
class ClientStripe {

  /**
   * Version de l'API Stripe, la seule du projet : la changer demande de relire docs/paiement.md.
   */
  static final String VERSION_API = "2026-12-16.endive";

  private static final System.Logger JOURNAL = System.getLogger(ClientStripe.class.getName());
  private static final String SURE = "[A-Za-z0-9_.\\[\\]-]{1,100}";

  private final HttpClient client;
  private final ObjectMapper lecteur;
  private final URI api;
  private final String cleSecrete;
  private final Duration delai;

  ClientStripe(
      HttpClient client, ObjectMapper lecteur, URI api, String cleSecrete, Duration delai) {
    this.client = client;
    this.lecteur = lecteur;
    this.api = api;
    this.cleSecrete = cleSecrete;
    this.delai = delai;
  }

  JsonNode formulaire(String chemin, Map<String, String> champs, String cleIdempotence) {
    return poster(chemin, "application/x-www-form-urlencoded", encoder(champs), cleIdempotence);
  }

  JsonNode json(String chemin, Object corps, String cleIdempotence) {
    return poster(chemin, "application/json", lecteur.writeValueAsString(corps), cleIdempotence);
  }

  JsonNode lire(String chemin) {
    return appeler(base(chemin).GET().build());
  }

  private JsonNode poster(String chemin, String type, String corps, String cleIdempotence) {
    HttpRequest.Builder requete =
        base(chemin).header("Content-Type", type).POST(HttpRequest.BodyPublishers.ofString(corps));
    if (cleIdempotence != null) {
      requete.header("Idempotency-Key", cleIdempotence);
    }
    return appeler(requete.build());
  }

  private HttpRequest.Builder base(String chemin) {
    return HttpRequest.newBuilder(api.resolve(chemin))
        .timeout(delai)
        .header("Authorization", "Bearer " + cleSecrete)
        .header("Stripe-Version", VERSION_API);
  }

  private JsonNode appeler(HttpRequest requete) {
    try {
      HttpResponse<String> reponse = client.send(requete, HttpResponse.BodyHandlers.ofString());
      if (reponse.statusCode() / 100 != 2) {
        journaliserRefus(requete, reponse);
        throw new PrestataireIndisponibleException(
            "Stripe a refuse l'appel (statut " + reponse.statusCode() + ")");
      }
      return lecteur.readTree(reponse.body());
    } catch (IOException | JacksonException panne) {
      throw new PrestataireIndisponibleException("Stripe ne repond pas");
    } catch (InterruptedException interruption) {
      Thread.currentThread().interrupt();
      throw new PrestataireIndisponibleException("Appel a Stripe interrompu");
    }
  }

  /** Le chemin cite seulement des identifiants Stripe, jamais une donnee personnelle. */
  private void journaliserRefus(HttpRequest requete, HttpResponse<String> reponse) {
    JsonNode erreur = erreurDe(reponse.body());
    JOURNAL.log(
        System.Logger.Level.WARNING,
        "Stripe refuse {0} {1} : statut={2} type={3} code={4} param={5} request-id={6}",
        requete.method(),
        requete.uri().getPath(),
        reponse.statusCode(),
        sur(erreur.path("type").asString("")),
        sur(erreur.path("code").asString("")),
        sur(erreur.path("param").asString("")),
        sur(reponse.headers().firstValue("Request-Id").orElse("")));
  }

  private JsonNode erreurDe(String corps) {
    try {
      return lecteur.readTree(corps).path("error");
    } catch (JacksonException illisible) {
      return lecteur.createObjectNode();
    }
  }

  /** Une valeur hors du format attendu n'est pas recopiee : pas d'injection dans le journal. */
  static String sur(String valeur) {
    return valeur.matches(SURE) ? valeur : "-";
  }

  private static String encoder(Map<String, String> champs) {
    return champs.entrySet().stream()
        .map(champ -> encoder(champ.getKey()) + "=" + encoder(champ.getValue()))
        .collect(Collectors.joining("&"));
  }

  private static String encoder(String valeur) {
    return URLEncoder.encode(valeur, StandardCharsets.UTF_8);
  }
}
