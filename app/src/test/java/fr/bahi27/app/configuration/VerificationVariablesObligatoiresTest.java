package fr.bahi27.app.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.diagnostics.FailureAnalysis;
import org.springframework.mock.env.MockEnvironment;

class VerificationVariablesObligatoiresTest {

  @Test
  void seul_le_profil_dev_est_dispense_des_variables() {
    MockEnvironment dev = new MockEnvironment();
    dev.setActiveProfiles("dev");
    MockEnvironment devEtProd = new MockEnvironment();
    devEtProd.setActiveProfiles("dev", "prod");

    assertThatCode(() -> VerificationVariablesObligatoires.verifier(dev))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> VerificationVariablesObligatoires.verifier(devEtProd))
        .isInstanceOf(ConfigurationInvalideException.class);
  }

  @Test
  void une_variable_vide_compte_comme_absente() {
    MockEnvironment environnement = complet();
    environnement.setProperty("DATABASE_PASSWORD", " ");

    assertThatThrownBy(() -> VerificationVariablesObligatoires.verifier(environnement))
        .hasMessageContaining("DATABASE_PASSWORD")
        .hasMessageNotContaining("DATABASE_URL");
  }

  @Test
  void toutes_les_variables_presentes_l_application_peut_demarrer() {
    assertThatCode(() -> VerificationVariablesObligatoires.verifier(complet()))
        .doesNotThrowAnyException();
  }

  @Test
  void le_mode_smtp_par_defaut_exige_le_serveur_et_l_expediteur() {
    MockEnvironment environnement = complet();
    environnement.setProperty("BAHI27_SMTP_HOTE", "");

    assertThatThrownBy(() -> VerificationVariablesObligatoires.verifier(environnement))
        .hasMessageContaining("BAHI27_SMTP_HOTE est obligatoire en mode smtp")
        .hasMessageNotContaining("BAHI27_COURRIEL_EXPEDITEUR");
  }

  @Test
  void le_mode_journal_est_refuse_hors_developpement_et_le_mode_inactif_dispense_du_smtp() {
    MockEnvironment journal = complet();
    journal.setProperty(VerificationVariablesObligatoires.COURRIEL_MODE, "Journal");
    MockEnvironment inactif = new MockEnvironment();
    VerificationVariablesObligatoires.OBLIGATOIRES.forEach(v -> inactif.setProperty(v, "x"));
    inactif.setProperty(VerificationVariablesObligatoires.ORIGINES, "https://a.fr");
    inactif.setProperty(VerificationVariablesObligatoires.COURRIEL_MODE, "inactif");

    assertThatThrownBy(() -> VerificationVariablesObligatoires.verifier(journal))
        .hasMessageContaining("reserve au profil dev");
    assertThatCode(() -> VerificationVariablesObligatoires.verifier(inactif))
        .doesNotThrowAnyException();
  }

  @Test
  void le_paiement_simule_est_refuse_hors_developpement_et_stripe_exige_ses_cles() {
    MockEnvironment simulation = complet();
    simulation.setProperty(VerificationVariablesObligatoires.PAIEMENT_MODE, "Simulation");
    MockEnvironment stripe = complet();
    stripe.setProperty(VerificationVariablesObligatoires.PAIEMENT_MODE, "stripe");
    stripe.setProperty("BAHI27_STRIPE_CLE_SECRETE", "sk_test_x");
    MockEnvironment stripeComplet = complet();
    stripeComplet.setProperty(VerificationVariablesObligatoires.PAIEMENT_MODE, "stripe");
    VerificationVariablesObligatoires.PAIEMENT_STRIPE.forEach(
        v -> stripeComplet.setProperty(v, "x"));

    assertThatThrownBy(() -> VerificationVariablesObligatoires.verifier(simulation))
        .hasMessageContaining("BAHI27_PAIEMENT_MODE=simulation est reserve au profil dev");
    assertThatThrownBy(() -> VerificationVariablesObligatoires.verifier(stripe))
        .hasMessageContaining("BAHI27_STRIPE_SECRET_WEBHOOK est obligatoire en mode stripe")
        .hasMessageNotContaining("BAHI27_STRIPE_CLE_SECRETE");
    assertThatCode(() -> VerificationVariablesObligatoires.verifier(stripeComplet))
        .doesNotThrowAnyException();
  }

  @Test
  void l_antivirus_clamav_exige_son_hote_et_une_valeur_inconnue_est_refusee() {
    MockEnvironment sansHote = complet();
    sansHote.setProperty(VerificationVariablesObligatoires.ANTIVIRUS_MODE, "ClamAV");
    MockEnvironment inconnu = complet();
    inconnu.setProperty(VerificationVariablesObligatoires.ANTIVIRUS_MODE, "clamd");
    MockEnvironment avecHote = complet();
    avecHote.setProperty(VerificationVariablesObligatoires.ANTIVIRUS_MODE, "clamav");
    avecHote.setProperty(VerificationVariablesObligatoires.CLAMAV_HOTE, "clamav");

    assertThatThrownBy(() -> VerificationVariablesObligatoires.verifier(sansHote))
        .hasMessageContaining("BAHI27_CLAMAV_HOTE est obligatoire en mode clamav");
    assertThatThrownBy(() -> VerificationVariablesObligatoires.verifier(inconnu))
        .hasMessageContaining("BAHI27_ANTIVIRUS_MODE vaut clamav ou inactif");
    assertThatCode(() -> VerificationVariablesObligatoires.verifier(avecHote))
        .doesNotThrowAnyException();
  }

  @Test
  void l_analyse_renvoie_vers_la_documentation() {
    FailureAnalysis analyse =
        new AnalyseConfigurationManquante()
            .analyze(new ConfigurationInvalideException(java.util.List.of("X est obligatoire")));

    assertThat(analyse.getDescription()).contains("X est obligatoire");
    assertThat(analyse.getAction()).contains("docs/mise-en-production.md");
  }

  private static MockEnvironment complet() {
    MockEnvironment environnement = new MockEnvironment();
    VerificationVariablesObligatoires.OBLIGATOIRES.forEach(
        variable -> environnement.setProperty(variable, "valeur"));
    VerificationVariablesObligatoires.COURRIEL_SMTP.forEach(
        variable -> environnement.setProperty(variable, "valeur"));
    environnement.setProperty(
        VerificationVariablesObligatoires.ORIGINES, "https://a.fr, http://localhost:8443");
    return environnement;
  }
}
