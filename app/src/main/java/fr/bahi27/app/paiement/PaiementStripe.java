package fr.bahi27.app.paiement;

import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import fr.bahi27.domain.payment.SessionPaiement;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Stripe par son API HTTP, sans bibliotheque : Checkout heberge (aucune donnee de carte chez nous),
 * remboursements avec cle d'idempotence, webhooks signes. La cle secrete n'est jamais journalisee.
 */
public class PaiementStripe implements Paiement {

  private final HttpClient client;
  private final ObjectMapper lecteur;
  private final ConfigurationStripe configuration;
  private final SignatureStripe signature;
  private final Clock horloge;

  /** Adresse de l'API, cle secrete et delai des appels. */
  public record ConfigurationStripe(URI api, String cleSecrete, Duration delai) {}

  public PaiementStripe(
      HttpClient client,
      ObjectMapper lecteur,
      ConfigurationStripe configuration,
      SignatureStripe signature,
      Clock horloge) {
    this.client = client;
    this.lecteur = lecteur;
    this.configuration = configuration;
    this.signature = signature;
    this.horloge = horloge;
  }

  @Override
  public boolean actif() {
    return true;
  }

  @Override
  public SessionPaiement ouvrir(DemandePaiement demande) {
    Map<String, String> champs = new LinkedHashMap<>();
    champs.put("mode", "payment");
    champs.put("client_reference_id", String.valueOf(demande.paiementId()));
    champs.put("success_url", demande.urlRetour());
    champs.put("cancel_url", demande.urlAbandon());
    champs.put("line_items[0][quantity]", "1");
    champs.put("line_items[0][price_data][currency]", "eur");
    champs.put("line_items[0][price_data][unit_amount]", String.valueOf(demande.montantCentimes()));
    champs.put("line_items[0][price_data][product_data][name]", demande.libelle());
    champs.put("payment_intent_data[metadata][paiement_id]", String.valueOf(demande.paiementId()));
    JsonNode session = appeler("/v1/checkout/sessions", champs, null);
    return new SessionPaiement(
        session.path("id").asString(), session.path("url").asString(), false);
  }

  @Override
  public void rembourser(String paiementExterne, long montantCentimes, String cleIdempotence) {
    Map<String, String> champs = new LinkedHashMap<>();
    champs.put("payment_intent", paiementExterne);
    champs.put("amount", String.valueOf(montantCentimes));
    appeler("/v1/refunds", champs, cleIdempotence);
  }

  @Override
  public EvenementPaiement lireEvenement(String corps, String entete) {
    signature.verifier(corps, entete, horloge.instant());
    return LectureEvenementStripe.lire(lecteur, corps);
  }

  private JsonNode appeler(String chemin, Map<String, String> champs, String cleIdempotence) {
    try {
      HttpResponse<String> reponse =
          client.send(
              requete(chemin, champs, cleIdempotence), HttpResponse.BodyHandlers.ofString());
      if (reponse.statusCode() / 100 != 2) {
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

  private HttpRequest requete(String chemin, Map<String, String> champs, String cleIdempotence) {
    HttpRequest.Builder requete =
        HttpRequest.newBuilder(configuration.api().resolve(chemin))
            .timeout(configuration.delai())
            .header("Authorization", "Bearer " + configuration.cleSecrete())
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(encoder(champs)));
    if (cleIdempotence != null) {
      requete.header("Idempotency-Key", cleIdempotence);
    }
    return requete.build();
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
