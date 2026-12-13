package fr.bahi27.domain.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AnnulationAvecMotifTest {

  private static final Instant MAINTENANT = Instant.parse("2026-06-01T10:00:00Z");
  private static final Instant PLUS_TARD = MAINTENANT.plus(Duration.ofHours(1));
  private static final AdresseIntervention ADRESSE =
      new AdresseIntervention("12 rue des Lilas", "75011", "Paris", "France");

  @Test
  void annule_une_mission_planifiee_ou_en_cours_et_garde_le_motif_nettoye() {
    for (StatutMission statut :
        new StatutMission[] {StatutMission.PLANIFIEE, StatutMission.EN_COURS}) {
      Mission mission = mission(statut, null);

      mission.annulerAvecMotif("  Artisan   injoignable  ", PLUS_TARD);

      assertEquals(StatutMission.ANNULEE, mission.getStatut());
      assertEquals("Artisan injoignable", mission.getMotifAnnulation());
      assertEquals(PLUS_TARD, mission.getModifieLe());
    }
  }

  @Test
  void refuse_un_motif_absent_trop_court_ou_trop_long() {
    Mission mission = mission(StatutMission.PLANIFIEE, null);

    assertThrows(RegleMetierException.class, () -> mission.annulerAvecMotif(null, PLUS_TARD));
    assertThrows(RegleMetierException.class, () -> mission.annulerAvecMotif(" abc ", PLUS_TARD));
    assertThrows(
        RegleMetierException.class, () -> mission.annulerAvecMotif("x".repeat(501), PLUS_TARD));
    assertEquals(StatutMission.PLANIFIEE, mission.getStatut());
    assertNull(mission.getMotifAnnulation());
  }

  @Test
  void refuse_une_mission_terminee_ou_deja_annulee() {
    for (StatutMission statut :
        new StatutMission[] {StatutMission.TERMINEE, StatutMission.ANNULEE}) {
      Mission mission = mission(statut, null);
      assertThrows(
          RegleMetierException.class, () -> mission.annulerAvecMotif("Doublon signale", PLUS_TARD));
    }
  }

  @Test
  void la_reconstitution_garde_le_motif() {
    assertEquals("Doublon", mission(StatutMission.ANNULEE, "Doublon").getMotifAnnulation());
  }

  private static Mission mission(StatutMission statut, String motif) {
    return new Mission(
        1L, 2L, 100L, ADRESSE, PLUS_TARD, null, null, statut, MAINTENANT, MAINTENANT, motif);
  }
}
