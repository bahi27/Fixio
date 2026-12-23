package fr.bahi27.app.paiement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.DemandeTransfert;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.PaiementRecu;
import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import fr.bahi27.domain.payment.SessionPaiement;
import fr.bahi27.domain.payment.TypeEvenementPaiement;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** L'adaptateur contre un faux Stripe local : rien ne sort de la machine. */
class PaiementStripeTest {

  private static final Instant MAINTENANT = FauxServeurStripe.MAINTENANT;

  private FauxServeurStripe faux;
  private List<Map<String, String>> recues;
  private Map<String, String> reponses;
  private PaiementStripe stripe;
  private final SignatureStripe signature = new SignatureStripe("whsec_test");

  @BeforeEach
  void demarrer() throws IOException {
    faux = new FauxServeurStripe();
    recues = faux.recues;
    reponses = faux.reponses;
    stripe = faux.adaptateur(new SignatureStripe("whsec_connect"), signature);
  }

  @AfterEach
  void arreter() {
    faux.arreter();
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
    assertThat(appel.get("version")).isEqualTo(ClientStripe.VERSION_API);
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

    faux.statut = 402;
    assertThatThrownBy(() -> stripe.rembourser("pi_1", 12_000, "remboursement-7"))
        .isInstanceOf(PrestataireIndisponibleException.class)
        .hasMessageNotContaining("sk_test");
    faux.arreter();
    assertThatThrownBy(() -> stripe.rembourser("pi_1", 12_000, "remboursement-7"))
        .isInstanceOf(PrestataireIndisponibleException.class);
  }

  @Test
  void les_evenements_signes_sont_traduits_et_les_autres_ignores() {
    assertThat(lire(session("evt_1", "paid", "7")))
        .isEqualTo(
            EvenementPaiement.paye("evt_1", new PaiementRecu(7L, "cs_1", "pi_1", 12_000, "eur")));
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
  void les_transferts_et_tous_les_litiges_sont_traduits() {
    assertThat(lire(transfert("evt_t1", "transfer.created", "\"7\"")).connect())
        .isEqualTo(new EvenementPaiement.Connect("acct_1", "tr_1", 7L));
    assertThat(lire(transfert("evt_t2", "transfer.reversed", "\"x\"")))
        .isEqualTo(
            new EvenementPaiement(
                "evt_t2",
                TypeEvenementPaiement.TRANSFERT_ANNULE,
                new EvenementPaiement.Connect("acct_1", "tr_1", null)));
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
        "status":"complete","payment_status":"%s","client_reference_id":"%s",
        "payment_intent":"pi_1","amount_total":12000,"currency":"eur"}}}"""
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
