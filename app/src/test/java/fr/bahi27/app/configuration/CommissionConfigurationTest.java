package fr.bahi27.app.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.common.RegleMetierException;
import org.junit.jupiter.api.Test;

class CommissionConfigurationTest {

  private final PaiementServicesConfiguration configuration = new PaiementServicesConfiguration();

  @Test
  void la_commission_configuree_est_un_pourcentage_entier_de_0_a_99() {
    assertThat(configuration.commission(10).sur(45_000)).isEqualTo(4_500);
    assertThat(configuration.commission(0).sur(45_000)).isZero();
    assertThatThrownBy(() -> configuration.commission(100))
        .isInstanceOf(RegleMetierException.class);
    assertThatThrownBy(() -> configuration.commission(-5))
        .isInstanceOf(RegleMetierException.class);
  }
}
