package fr.bahi27.app.paiement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.PaiementRecu;
import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import fr.bahi27.domain.payment.SessionLue;
import fr.bahi27.domain.payment.TypeEvenementPaiement;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Comptes Accounts v2, sessions relues et diagnostic des refus, contre un faux Stripe local. */
class ComptesEtSessionsStripeTest {

  private FauxServeurStripe faux;
  private PaiementStripe stripe;
  private final SignatureStripe connect = new SignatureStripe("whsec_connect");

  @BeforeEach
  void demarrer() throws IOException {
    faux = new FauxServeurStripe();
    stripe = faux.adaptateur(new SignatureStripe("whsec_test"), connect);
  }

  @AfterEach
  void arreter() {
    faux.arreter();
  }

  private Map<String, String> appel() {
    return faux.recues.getFirst();
  }

  @Test
  void le_compte_est_cree_avec_l_api_v2_en_json_avec_la_version_et_la_cle() {
    faux.reponses.put("/v2/core/accounts", "{\"id\":\"acct_1\",\"object\":\"v2.core.account\"}");

    assertThat(stripe.creerCompteVersement(9L, "artisan@exemple.fr", "compte-versement-v2-9"))
        .isEqualTo("acct_1");

    assertThat(appel().get("methode")).isEqualTo("POST");
    assertThat(appel().get("type")).isEqualTo("application/json");
    assertThat(appel().get("version")).isEqualTo(ClientStripe.VERSION_API);
    assertThat(appel().get("cle")).isEqualTo("compte-versement-v2-9");
    JsonNode corps = JsonMapper.builder().build().readTree(appel().get("corps"));
    assertThat(corps.path("contact_email").asString()).isEqualTo("artisan@exemple.fr");
    assertThat(corps.path("dashboard").asString()).isEqualTo("express");
    assertThat(corps.path("identity").path("country").asString()).isEqualTo("FR");
    JsonNode responsabilites = corps.path("defaults").path("responsibilities");
    assertThat(responsabilites.path("fees_collector").asString()).isEqualTo("application");
    assertThat(responsabilites.path("losses_collector").asString()).isEqualTo("application");
    assertThat(corps.at("/configuration/recipient/capabilities/stripe_balance/stripe_transfers"))
        .hasToString("{\"requested\":true}");
  }

  @Test
  void le_compte_n_envoie_que_l_e_mail_et_la_reference_du_profil() {
    faux.reponses.put("/v2/core/accounts", "{\"id\":\"acct_1\"}");

    stripe.creerCompteVersement(9L, "artisan@exemple.fr", "compte-versement-v2-9");

    JsonNode corps = JsonMapper.builder().build().readTree(appel().get("corps"));
    assertThat(corps.propertyNames())
        .containsExactlyInAnyOrder(
            "contact_email", "dashboard", "identity", "defaults", "configuration", "metadata");
    assertThat(corps.path("identity").propertyNames()).containsExactly("country");
    assertThat(corps.path("metadata")).hasToString("{\"profil_artisan_id\":\"9\"}");
  }

  @Test
  void le_lien_d_inscription_utilise_l_api_v2_et_nos_pages_de_retour() {
    faux.reponses.put(
        "/v2/core/account_links", "{\"url\":\"https://connect.stripe.test/setup/1\"}");

    assertThat(stripe.lienActivation("acct_1", "https://site/retour", "https://site/encore"))
        .isEqualTo("https://connect.stripe.test/setup/1");

    JsonNode corps = JsonMapper.builder().build().readTree(appel().get("corps"));
    assertThat(corps.path("account").asString()).isEqualTo("acct_1");
    assertThat(corps.at("/use_case/type").asString()).isEqualTo("account_onboarding");
    assertThat(corps.at("/use_case/account_onboarding/return_url").asString())
        .isEqualTo("https://site/retour");
    assertThat(corps.at("/use_case/account_onboarding/refresh_url").asString())
        .isEqualTo("https://site/encore");
    assertThat(appel().get("version")).isEqualTo(ClientStripe.VERSION_API);
  }

  @Test
  void seule_une_capacite_de_transfert_active_rend_le_compte_actif() {
    faux.reponses.put("/v2/core/accounts/acct_1", compteV2("active"));
    faux.reponses.put("/v2/core/accounts/acct_2", compteV2("pending"));
    faux.reponses.put("/v2/core/accounts/acct_3", compteV2("restricted"));
    faux.reponses.put("/v2/core/accounts/acct_4", compteV2("inconnu"));
    faux.reponses.put("/v2/core/accounts/acct_5", "{\"capabilities\":{\"transfers\":\"active\"}}");

    assertThat(stripe.etatCompte("acct_1")).isEqualTo(EtatCompteVersement.ACTIF);
    assertThat(stripe.etatCompte("acct_2")).isEqualTo(EtatCompteVersement.EN_ATTENTE);
    assertThat(stripe.etatCompte("acct_3")).isEqualTo(EtatCompteVersement.RESTREINT);
    assertThat(stripe.etatCompte("acct_4")).isEqualTo(EtatCompteVersement.EN_ATTENTE);
    assertThat(stripe.etatCompte("acct_5")).isEqualTo(EtatCompteVersement.EN_ATTENTE);
    assertThat(appel().get("methode")).isEqualTo("GET");
    assertThat(appel().get("requete")).isEqualTo("include%5B0%5D=configuration.recipient");
  }

  @Test
  void un_evenement_de_compte_dit_seulement_quel_compte_relire() {
    String corps =
        """
        {"id":"evt_c","type":"account.updated","data":{"object":{"id":"acct_1",
        "capabilities":{"transfers":"active"}}}}""";

    EvenementPaiement lu = stripe.lireEvenement(corps, connect.signerEntete(corps, maintenant()));

    assertThat(lu.type()).isEqualTo(TypeEvenementPaiement.COMPTE_MIS_A_JOUR);
    assertThat(lu.connect()).isEqualTo(new EvenementPaiement.Connect("acct_1", null, null));
  }

  @Test
  void la_session_relue_dit_si_elle_est_ouverte_payee_en_cours_ou_expiree() {
    faux.reponses.put(
        "/v1/checkout/sessions/cs_1",
        "{\"id\":\"cs_1\",\"status\":\"open\",\"url\":\"https://checkout.stripe.test/c/1\"}");
    faux.reponses.put("/v1/checkout/sessions/cs_2", sessionTerminee("cs_2", "paid"));
    faux.reponses.put("/v1/checkout/sessions/cs_3", sessionTerminee("cs_3", "unpaid"));
    faux.reponses.put("/v1/checkout/sessions/cs_4", "{\"id\":\"cs_4\",\"status\":\"expired\"}");

    assertThat(stripe.lireSession("cs_1"))
        .isEqualTo(
            new SessionLue(
                "cs_1", SessionLue.Etat.OUVERTE, "https://checkout.stripe.test/c/1", null));
    assertThat(stripe.lireSession("cs_2"))
        .isEqualTo(
            new SessionLue(
                "cs_2",
                SessionLue.Etat.PAYEE,
                null,
                new PaiementRecu(7L, "cs_2", "pi_2", 12_000, "eur")));
    assertThat(stripe.lireSession("cs_3").etat()).isEqualTo(SessionLue.Etat.EN_COURS);
    assertThat(stripe.lireSession("cs_4").etat()).isEqualTo(SessionLue.Etat.EXPIREE);
    assertThat(appel().get("version")).isEqualTo(ClientStripe.VERSION_API);
  }

  @Test
  void expirer_vise_la_session_et_une_reference_douteuse_n_est_jamais_envoyee() {
    stripe.expirerSession("cs_1");

    assertThat(appel().get("chemin")).isEqualTo("/v1/checkout/sessions/cs_1/expire");
    assertThat(appel().get("methode")).isEqualTo("POST");
    assertThatThrownBy(() -> stripe.lireSession("../v1/refunds"))
        .isInstanceOf(PrestataireIndisponibleException.class);
    assertThat(faux.recues).hasSize(1);
  }

  @Test
  void un_refus_est_journalise_par_type_code_parametre_et_requete_sans_cle_ni_message() {
    faux.statut = 400;
    faux.reponses.put(
        "/v2/core/accounts",
        """
        {"error":{"type":"invalid_request_error","code":"parameter_missing",
        "param":"contact_email","message":"artisan@exemple.fr est invalide"}}""");
    List<String> journal = capturer();

    assertThatThrownBy(() -> stripe.creerCompteVersement(9L, "artisan@exemple.fr", "c"))
        .isInstanceOf(PrestataireIndisponibleException.class)
        .hasMessageNotContaining("artisan");

    assertThat(journal).hasSize(1);
    assertThat(journal.getFirst())
        .contains("invalid_request_error", "parameter_missing", "contact_email", "req_test_1")
        .doesNotContain("sk_test", "artisan@exemple.fr", "invalide");
  }

  @Test
  void une_valeur_douteuse_n_est_pas_recopiee_dans_le_journal() {
    assertThat(ClientStripe.sur("parameter_missing")).isEqualTo("parameter_missing");
    assertThat(ClientStripe.sur("a\nfaux journal")).isEqualTo("-");
    assertThat(ClientStripe.sur("")).isEqualTo("-");
  }

  @Test
  void un_webhook_mal_signe_laisse_un_avertissement() {
    List<String> journal = capturer(PaiementStripe.class);

    assertThatThrownBy(() -> stripe.lireEvenement("{}", "t=1,v1=00"))
        .isInstanceOf(RuntimeException.class);

    assertThat(journal).containsExactly("Webhook Stripe refuse : signature invalide");
  }

  private List<String> capturer() {
    return capturer(ClientStripe.class);
  }

  /** Messages formates du journal de la classe, le temps du test. */
  private static List<String> capturer(Class<?> classe) {
    List<String> messages = new CopyOnWriteArrayList<>();
    Logger journal = Logger.getLogger(classe.getName());
    journal.addHandler(
        new Handler() {
          @Override
          public void publish(LogRecord entree) {
            messages.add(new java.util.logging.SimpleFormatter().formatMessage(entree));
          }

          @Override
          public void flush() {}

          @Override
          public void close() {}
        });
    return messages;
  }

  private static java.time.Instant maintenant() {
    return FauxServeurStripe.MAINTENANT;
  }

  private static String compteV2(String statut) {
    return """
        {"id":"acct","object":"v2.core.account","configuration":{"recipient":{"capabilities":
        {"stripe_balance":{"stripe_transfers":{"status":"%s"}}}}}}"""
        .formatted(statut);
  }

  private static String sessionTerminee(String id, String paiement) {
    return """
        {"id":"%s","status":"complete","payment_status":"%s","client_reference_id":"7",
        "payment_intent":"pi_2","amount_total":12000,"currency":"eur"}"""
        .formatted(id, paiement);
  }
}
