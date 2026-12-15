package fr.bahi27.app.planification;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;

class RepriseVersementsPlanifieeTest {

  @Test
  void la_reprise_est_planifiee_toutes_les_quinze_minutes_par_defaut() throws Exception {
    Scheduled planification =
        RepriseVersementsPlanifiee.class.getMethod("declencher").getAnnotation(Scheduled.class);

    assertThat(planification.fixedDelayString())
        .isEqualTo("${bahi27.versements.reprise-delai-ms:900000}");
  }
}
