package fr.bahi27.app.paiement;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.DemandeTransfert;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import fr.bahi27.domain.payment.SessionLue;
import fr.bahi27.domain.payment.SessionPaiement;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Stripe par son API HTTP, sans bibliotheque : Checkout heberge (aucune donnee de carte chez nous),
 * comptes des artisans avec l'API v2 (Accounts v2, configuration recipient : aucune donnee
 * d'identite ni bancaire chez nous), transferts separes qui citent la charge d'origine, cles
 * d'idempotence, webhooks signes. La cle secrete n'est jamais journalisee.
 */
public class PaiementStripe implements Paiement {

  private static final System.Logger JOURNAL = System.getLogger(PaiementStripe.class.getName());

  /** Frais et pertes a la charge de la plateforme : seule valeur admise avec l'Express. */
  private static final Map<String, Object> PLATEFORME_RESPONSABLE =
      Map.of("fees_collector", "application", "losses_collector", "application");

  /** Configuration recipient : recevoir des transferts sur le solde Stripe de l'artisan. */
  private static final Map<String, Object> RECOIT_DES_TRANSFERTS =
      Map.of(
          "capabilities",
          Map.of("stripe_balance", Map.of("stripe_transfers", Map.of("requested", true))));

  private final ClientStripe stripe;
  private final ConfigurationStripe configuration;
  private final ObjectMapper lecteur;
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
    this.stripe =
        new ClientStripe(
            client,
            lecteur,
            configuration.api(),
            configuration.cleSecrete(),
            configuration.delai());
    this.configuration = configuration;
    this.lecteur = lecteur;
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
    JsonNode session = stripe.formulaire("/v1/checkout/sessions", champs, null);
    return new SessionPaiement(
        session.path("id").asString(), session.path("url").asString(), false);
  }

  @Override
  public SessionLue lireSession(String session) {
    return SessionStripe.lire(stripe.lire("/v1/checkout/sessions/" + segment(session)));
  }

  @Override
  public void expirerSession(String session) {
    stripe.formulaire("/v1/checkout/sessions/" + segment(session) + "/expire", Map.of(), null);
  }

  @Override
  public void rembourser(String paiementExterne, long montantCentimes, String cleIdempotence) {
    Map<String, String> champs = new LinkedHashMap<>();
    champs.put("payment_intent", paiementExterne);
    champs.put("amount", String.valueOf(montantCentimes));
    stripe.formulaire("/v1/refunds", champs, cleIdempotence);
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
    JOURNAL.log(System.Logger.Level.WARNING, "Webhook Stripe refuse : signature invalide");
    throw refus;
  }

  /**
   * Compte Accounts v2 en France, tableau de bord Express, frais et pertes a la charge de la
   * plateforme, configuration recipient pour recevoir des transferts. Stripe exige l'adresse e-mail
   * pour cette configuration ; aucune autre donnee n'est envoyee.
   */
  @Override
  public String creerCompteVersement(Long profilArtisanId, String email, String cleIdempotence) {
    Map<String, Object> corps =
        Map.of(
            "contact_email", email,
            "dashboard", "express",
            "identity", Map.of("country", "FR"),
            "defaults", Map.of("responsibilities", PLATEFORME_RESPONSABLE),
            "configuration", Map.of("recipient", RECOIT_DES_TRANSFERTS),
            "metadata", Map.of("profil_artisan_id", String.valueOf(profilArtisanId)));
    return stripe.json("/v2/core/accounts", corps, cleIdempotence).path("id").asString();
  }

  /** Lien d'inscription de l'API v2, la seule qui accepte un compte Accounts v2. */
  @Override
  public String lienActivation(String compteExterne, String urlRetour, String urlRafraichir) {
    Map<String, Object> corps =
        Map.of(
            "account",
            compteExterne,
            "use_case",
            Map.of(
                "type",
                "account_onboarding",
                "account_onboarding",
                Map.of("refresh_url", urlRafraichir, "return_url", urlRetour)));
    return stripe.json("/v2/core/account_links", corps, null).path("url").asString();
  }

  /** La configuration recipient n'est rendue que si elle est demandee. */
  @Override
  public EtatCompteVersement etatCompte(String compteExterne) {
    return EtatCompteStripe.lire(
        stripe.lire(
            "/v2/core/accounts/"
                + segment(compteExterne)
                + "?include%5B0%5D=configuration.recipient"));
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
    return stripe.formulaire("/v1/transfers", champs, cleIdempotence).path("id").asString();
  }

  @Override
  public void annulerTransfert(String transfertExterne, long montantCentimes, String cle) {
    Map<String, String> champs = new LinkedHashMap<>();
    champs.put("amount", String.valueOf(montantCentimes));
    stripe.formulaire("/v1/transfers/" + segment(transfertExterne) + "/reversals", champs, cle);
  }

  private String chargeDOrigine(String paiementExterne) {
    JsonNode paiement = stripe.lire("/v1/payment_intents/" + segment(paiementExterne));
    String charge = paiement.path("latest_charge").asString("");
    if (charge.isBlank()) {
      throw new PrestataireIndisponibleException("Charge d'origine introuvable chez Stripe");
    }
    return charge;
  }

  /** Un identifiant Stripe dans un chemin : jamais de separateur ni de caractere special. */
  private static String segment(String identifiant) {
    if (identifiant == null || !identifiant.matches("[A-Za-z0-9_]{1,255}")) {
      throw new PrestataireIndisponibleException("Reference Stripe invalide");
    }
    return identifiant;
  }
}
