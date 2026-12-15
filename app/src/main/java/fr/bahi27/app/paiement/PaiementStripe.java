package fr.bahi27.app.paiement;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.DemandeTransfert;
import fr.bahi27.domain.payment.EtatCompteVersement;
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
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Stripe par son API HTTP, sans bibliotheque : Checkout heberge (aucune donnee de carte chez nous),
 * comptes Express des artisans (aucune donnee d'identite ni bancaire chez nous), transferts separes
 * qui citent la charge d'origine, cles d'idempotence, webhooks signes. La cle secrete n'est jamais
 * journalisee.
 */
public class PaiementStripe implements Paiement {

  private final HttpClient client;
  private final ObjectMapper lecteur;
  private final ConfigurationStripe configuration;
  private final List<SignatureStripe> signatures;
  private final Clock horloge;

  /** Adresse de l'API, cle secrete, delai des appels et nom du site affiche au client. */
  public record ConfigurationStripe(
      URI api, String cleSecrete, Duration delai, String nomApplication) {}

  /**
   * @param signatures secret du point de terminaison de la plateforme, puis, s'il existe, celui des
   *     evenements des comptes connectes
   */
  public PaiementStripe(
      HttpClient client,
      ObjectMapper lecteur,
      ConfigurationStripe configuration,
      List<SignatureStripe> signatures,
      Clock horloge) {
    this.client = client;
    this.lecteur = lecteur;
    this.configuration = configuration;
    this.signatures = List.copyOf(signatures);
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
    champs.put(
        "line_items[0][price_data][product_data][name]",
        configuration.nomApplication() + " : " + demande.libelle());
    champs.put("payment_intent_data[metadata][paiement_id]", String.valueOf(demande.paiementId()));
    JsonNode session = envoyer("/v1/checkout/sessions", champs, null);
    return new SessionPaiement(
        session.path("id").asString(), session.path("url").asString(), false);
  }

  @Override
  public void rembourser(String paiementExterne, long montantCentimes, String cleIdempotence) {
    Map<String, String> champs = new LinkedHashMap<>();
    champs.put("payment_intent", paiementExterne);
    champs.put("amount", String.valueOf(montantCentimes));
    envoyer("/v1/refunds", champs, cleIdempotence);
  }

  /** Essaie chaque secret : la plateforme et, s'il est configure, les comptes connectes. */
  @Override
  public EvenementPaiement lireEvenement(String corps, String entete) {
    RegleMetierException refus = new RegleMetierException(SignatureStripe.INVALIDE);
    for (SignatureStripe signature : signatures) {
      try {
        signature.verifier(corps, entete, horloge.instant());
        return LectureEvenementStripe.lire(lecteur, corps);
      } catch (RegleMetierException invalide) {
        refus = invalide;
      }
    }
    throw refus;
  }

  /** Compte Express en France, seulement pour recevoir des transferts ; aucune donnee envoyee. */
  @Override
  public String creerCompteVersement(Long profilArtisanId, String cleIdempotence) {
    Map<String, String> champs = new LinkedHashMap<>();
    champs.put("type", "express");
    champs.put("country", "FR");
    champs.put("capabilities[transfers][requested]", "true");
    champs.put("metadata[profil_artisan_id]", String.valueOf(profilArtisanId));
    return envoyer("/v1/accounts", champs, cleIdempotence).path("id").asString();
  }

  @Override
  public String lienActivation(String compteExterne, String urlRetour, String urlRafraichir) {
    Map<String, String> champs = new LinkedHashMap<>();
    champs.put("account", compteExterne);
    champs.put("refresh_url", urlRafraichir);
    champs.put("return_url", urlRetour);
    champs.put("type", "account_onboarding");
    return envoyer("/v1/account_links", champs, null).path("url").asString();
  }

  @Override
  public EtatCompteVersement etatCompte(String compteExterne) {
    return EtatCompteStripe.lire(lire("/v1/accounts/" + segment(compteExterne)));
  }

  /** La charge d'origine est lue sur le paiement du client, puis citee par le transfert. */
  @Override
  public String transferer(DemandeTransfert demande, String cleIdempotence) {
    String charge = chargeDOrigine(demande.paiementExterne());
    Map<String, String> champs = new LinkedHashMap<>();
    champs.put("amount", String.valueOf(demande.montantCentimes()));
    champs.put("currency", "eur");
    champs.put("destination", demande.compteExterne());
    champs.put("source_transaction", charge);
    champs.put("transfer_group", "mission-" + demande.missionId());
    champs.put("metadata[transfert_id]", String.valueOf(demande.transfertId()));
    champs.put("metadata[mission_id]", String.valueOf(demande.missionId()));
    return envoyer("/v1/transfers", champs, cleIdempotence).path("id").asString();
  }

  @Override
  public void annulerTransfert(String transfertExterne, long montantCentimes, String cle) {
    Map<String, String> champs = new LinkedHashMap<>();
    champs.put("amount", String.valueOf(montantCentimes));
    envoyer("/v1/transfers/" + segment(transfertExterne) + "/reversals", champs, cle);
  }

  private String chargeDOrigine(String paiementExterne) {
    JsonNode paiement = lire("/v1/payment_intents/" + segment(paiementExterne));
    String charge = paiement.path("latest_charge").asString("");
    if (charge.isBlank()) {
      throw new PrestataireIndisponibleException("Charge d'origine introuvable chez Stripe");
    }
    return charge;
  }

  private JsonNode envoyer(String chemin, Map<String, String> champs, String cleIdempotence) {
    HttpRequest.Builder requete =
        base(chemin)
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(encoder(champs)));
    if (cleIdempotence != null) {
      requete.header("Idempotency-Key", cleIdempotence);
    }
    return appeler(requete.build());
  }

  private JsonNode lire(String chemin) {
    return appeler(base(chemin).GET().build());
  }

  private HttpRequest.Builder base(String chemin) {
    return HttpRequest.newBuilder(configuration.api().resolve(chemin))
        .timeout(configuration.delai())
        .header("Authorization", "Bearer " + configuration.cleSecrete());
  }

  private JsonNode appeler(HttpRequest requete) {
    try {
      HttpResponse<String> reponse = client.send(requete, HttpResponse.BodyHandlers.ofString());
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

  /** Un identifiant Stripe dans un chemin : jamais de separateur ni de caractere special. */
  private static String segment(String identifiant) {
    if (identifiant == null || !identifiant.matches("[A-Za-z0-9_]{1,255}")) {
      throw new PrestataireIndisponibleException("Reference Stripe invalide");
    }
    return identifiant;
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
