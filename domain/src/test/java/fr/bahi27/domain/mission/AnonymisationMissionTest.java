package fr.bahi27.domain.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AnonymisationMissionTest {

  private static final Instant MAINTENANT = Instant.parse("2026-06-01T10:00:00Z");
  private static final AdresseIntervention ADRESSE =
      new AdresseIntervention("12 rue des Lilas", "69001", "Lyon", "France");

  @Test
  void une_mission_terminee_ou_annulee_perd_sa_rue_seulement() {
    for (StatutMission statut :
        new StatutMission[] {StatutMission.TERMINEE, StatutMission.ANNULEE}) {
      Mission mission = mission(statut);

      mission.anonymiserAdresse(MAINTENANT);

      assertEquals(
          new AdresseIntervention(Mission.RUE_SUPPRIMEE, "69001", "Lyon", "France"),
          mission.getAdresse());
    }
  }

  @Test
  void une_mission_planifiee_ou_en_cours_est_refusee() {
    assertThrows(
        RegleMetierException.class,
        () -> mission(StatutMission.PLANIFIEE).anonymiserAdresse(MAINTENANT));
    assertThrows(
        RegleMetierException.class,
        () -> mission(StatutMission.EN_COURS).anonymiserAdresse(MAINTENANT));
  }

  private static Mission mission(StatutMission statut) {
    return new Mission(
        1L, 2L, 100L, ADRESSE, MAINTENANT, null, null, statut, MAINTENANT, MAINTENANT);
  }
}
