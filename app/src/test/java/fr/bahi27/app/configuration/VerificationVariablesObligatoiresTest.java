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
    environnement.setProperty(
        VerificationVariablesObligatoires.ORIGINES, "https://a.fr, http://localhost:8443");
    return environnement;
  }
}
