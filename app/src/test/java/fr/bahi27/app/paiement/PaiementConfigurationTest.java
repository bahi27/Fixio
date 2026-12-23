package fr.bahi27.app.paiement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.DemandeTransfert;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.Paiement;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import tools.jackson.databind.json.JsonMapper;

class PaiementConfigurationTest {

  private final PaiementConfiguration configuration = new PaiementConfiguration();
  private final DemandePaiement demande =
      new DemandePaiement(1L, 100, "x", "https://r", "https://a");

  private Paiement pour(String mode, MockEnvironment env) {
    return configuration.paiement(mode, env, JsonMapper.builder().build());
  }

  @Test
  void chaque_mode_donne_son_adaptateur() {
    MockEnvironment env = new MockEnvironment();
    env.setProperty("bahi27.stripe.cle-secrete", "sk_test_x");
    env.setProperty("bahi27.application.nom", "Essai");
    env.setProperty("bahi27.stripe.secret-webhook", "whsec_x");

    assertThat(pour("inactif", env)).isInstanceOf(PaiementInactif.class);
    assertThat(pour(" Simulation ", env)).isInstanceOf(PaiementSimule.class);
    assertThat(pour("stripe", env)).isInstanceOf(PaiementStripe.class);
    assertThatThrownBy(() -> pour("paypal", env))
        .hasMessageContaining("inactif, stripe ou simulation");
  }

  @Test
  void une_cle_live_exige_un_choix_explicite() {
    MockEnvironment env = new MockEnvironment();
    env.setProperty("bahi27.stripe.cle-secrete", "sk_live_x");
    env.setProperty("bahi27.application.nom", "Essai");
    env.setProperty("bahi27.stripe.secret-webhook", "whsec_x");
    assertThatThrownBy(() -> pour("stripe", env)).hasMessage(PaiementConfiguration.LIVE_REFUSE);

    env.setProperty("bahi27.stripe.live", "true");
    assertThat(pour("stripe", env).actif()).isTrue();
  }

  @Test
  void l_adaptateur_inactif_refuse_tout_et_la_simulation_paie_sans_webhook() {
    Paiement inactif = new PaiementInactif();
    assertThat(inactif.actif()).isFalse();
    assertThatThrownBy(() -> inactif.ouvrir(demande)).isInstanceOf(RegleMetierException.class);
    assertThatThrownBy(() -> inactif.rembourser("pi", 1, "k"))
        .isInstanceOf(RegleMetierException.class);
    assertThatThrownBy(() -> inactif.lireEvenement("{}", "s"))
        .isInstanceOf(RegleMetierException.class);

    Paiement simule = new PaiementSimule();
    assertThat(simule.ouvrir(demande).payee()).isTrue();
    assertThat(simule.ouvrir(demande).url()).isEqualTo("https://r");
    simule.rembourser("pi", 1, "k");
    assertThatThrownBy(() -> simule.lireEvenement("{}", "s"))
        .isInstanceOf(RegleMetierException.class);
  }

  @Test
  void l_adaptateur_inactif_refuse_aussi_tout_versement() {
    Paiement inactif = new PaiementInactif();
    DemandeTransfert transfert = new DemandeTransfert(1L, 2L, "acct", "pi", 100);
    assertThatThrownBy(() -> inactif.creerCompteVersement(1L, "a@exemple.fr", "k"))
        .isInstanceOf(RegleMetierException.class);
    assertThatThrownBy(() -> inactif.lireSession("cs")).isInstanceOf(RegleMetierException.class);
    assertThatThrownBy(() -> inactif.expirerSession("cs")).isInstanceOf(RegleMetierException.class);
    assertThatThrownBy(() -> inactif.lienActivation("acct", "r", "f"))
        .isInstanceOf(RegleMetierException.class);
    assertThatThrownBy(() -> inactif.etatCompte("acct")).isInstanceOf(RegleMetierException.class);
    assertThatThrownBy(() -> inactif.transferer(transfert, "k"))
        .isInstanceOf(RegleMetierException.class);
    assertThatThrownBy(() -> inactif.annulerTransfert("tr", 1, "k"))
        .isInstanceOf(RegleMetierException.class);
  }

  @Test
  void la_simulation_active_le_compte_tout_de_suite_et_accepte_le_transfert() {
    Paiement simule = new PaiementSimule();
    assertThat(simule.creerCompteVersement(9L, "a@exemple.fr", "k")).isEqualTo("acct_simulation_9");
    assertThat(simule.lienActivation("acct", "https://retour", "https://encore"))
        .isEqualTo("https://retour");
    assertThat(simule.etatCompte("acct")).isEqualTo(EtatCompteVersement.ACTIF);
    assertThat(simule.transferer(new DemandeTransfert(5L, 2L, "acct", "pi", 100), "k"))
        .isEqualTo("tr_simulation_5");
    simule.annulerTransfert("tr", 1, "k");
  }

  @Test
  void le_secret_des_comptes_connectes_est_facultatif() {
    MockEnvironment env = new MockEnvironment();
    env.setProperty("bahi27.stripe.secret-webhook", "whsec_x");
    assertThat(PaiementConfiguration.signatures(env)).hasSize(1);
    env.setProperty("bahi27.stripe.secret-webhook-connect", " ");
    assertThat(PaiementConfiguration.signatures(env)).hasSize(1);
    env.setProperty("bahi27.stripe.secret-webhook-connect", "whsec_connect");
    assertThat(PaiementConfiguration.signatures(env)).hasSize(2);
  }
}
