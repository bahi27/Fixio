package fr.bahi27.domain.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class MissionTest {

  private static final Instant MAINTENANT = Instant.parse("2026-06-01T10:00:00Z");
  private static final Instant PLUS_TARD = MAINTENANT.plus(Duration.ofHours(2));
  private static final Instant DEMAIN = MAINTENANT.plus(Duration.ofDays(1));

  private static final AdresseIntervention ADRESSE =
      new AdresseIntervention("12 rue des Lilas", "75011", "Paris", "France");

  private static final Map<String, Consumer<Mission>> ACTIONS =
      Map.of(
          "planifier", mission -> mission.planifier(DEMAIN.plus(Duration.ofDays(1)), PLUS_TARD),
          "demarrer", mission -> mission.demarrer(PLUS_TARD),
          "terminer", mission -> mission.terminer(PLUS_TARD),
          "annuler", mission -> mission.annuler(PLUS_TARD));

  @Test
  void uneNouvelleMissionEstPlanifieeSansDate() {
    Mission mission = new Mission(7L, 50_000L, ADRESSE, MAINTENANT);

    assertEquals(StatutMission.PLANIFIEE, mission.getStatut());
    assertEquals(7L, mission.getOffreId());
    assertEquals(50_000L, mission.getPrixFinalCentimes());
    assertEquals(ADRESSE, mission.getAdresse());
    assertNull(mission.getDatePlanifiee());
    assertNull(mission.getDateDebut());
    assertNull(mission.getDateFin());
    assertEquals(MAINTENANT, mission.getCreeLe());
    assertEquals(MAINTENANT, mission.getModifieLe());
    assertTrue(mission.estActive());
  }

  @Test
  void laMissionExigeUneOffreUnPrixPositifEtUnStatut() {
    assertThrows(RegleMetierException.class, () -> new Mission(null, 1L, ADRESSE, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> new Mission(1L, null, ADRESSE, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> new Mission(1L, 0L, ADRESSE, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> new Mission(1L, -5L, ADRESSE, MAINTENANT));
    assertThrows(
        RegleMetierException.class,
        () -> new Mission(1L, 1L, 1L, ADRESSE, null, null, null, null, MAINTENANT, MAINTENANT));
  }

  @Test
  void planifierFixePuisDeplaceLaDateDansLeFutur() {
    Mission mission = new Mission(1L, 100L, ADRESSE, MAINTENANT);

    mission.planifier(DEMAIN, MAINTENANT);
    assertEquals(DEMAIN, mission.getDatePlanifiee());

    Instant apresDemain = DEMAIN.plus(Duration.ofDays(1));
    mission.planifier(apresDemain, PLUS_TARD);
    assertEquals(apresDemain, mission.getDatePlanifiee());
    assertEquals(PLUS_TARD, mission.getModifieLe());
    assertEquals(StatutMission.PLANIFIEE, mission.getStatut());
  }

  @Test
  void planifierRefuseUneDateAbsentePasseeOuImmediate() {
    Mission mission = new Mission(1L, 100L, ADRESSE, MAINTENANT);

    assertThrows(RegleMetierException.class, () -> mission.planifier(null, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> mission.planifier(MAINTENANT, MAINTENANT));
    assertThrows(
        RegleMetierException.class,
        () -> mission.planifier(MAINTENANT.minusSeconds(1), MAINTENANT));
    assertNull(mission.getDatePlanifiee());
  }

  @Test
  void planifieeVersEnCours() {
    Mission mission = missionEn(StatutMission.PLANIFIEE);

    mission.demarrer(PLUS_TARD);

    assertEquals(StatutMission.EN_COURS, mission.getStatut());
    assertEquals(PLUS_TARD, mission.getDateDebut());
    assertEquals(PLUS_TARD, mission.getModifieLe());
    assertTrue(mission.estActive());
  }

  @Test
  void demarrerExigeUneDatePlanifieeMaisPasDeLAttendre() {
    Mission mission = new Mission(1L, 100L, ADRESSE, MAINTENANT);

    assertThrows(RegleMetierException.class, () -> mission.demarrer(PLUS_TARD));
    assertEquals(StatutMission.PLANIFIEE, mission.getStatut());
    assertNull(mission.getDateDebut());

    mission.planifier(DEMAIN, MAINTENANT);
    mission.demarrer(PLUS_TARD);
    assertEquals(StatutMission.EN_COURS, mission.getStatut());
  }

  @Test
  void lAdresseEstObligatoireEtComplete() {
    assertThrows(RegleMetierException.class, () -> new Mission(1L, 100L, null, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> new AdresseIntervention(" ", "1", "V", "P"));
    assertThrows(RegleMetierException.class, () -> new AdresseIntervention("R", null, "V", "P"));
    assertThrows(RegleMetierException.class, () -> new AdresseIntervention("R", "1", "", "P"));
    assertThrows(RegleMetierException.class, () -> new AdresseIntervention("R", "1", "V", null));
  }

  @Test
  void enCoursVersTerminee() {
    Mission mission = missionEn(StatutMission.EN_COURS);

    mission.terminer(PLUS_TARD);

    assertEquals(StatutMission.TERMINEE, mission.getStatut());
    assertEquals(PLUS_TARD, mission.getDateFin());
    assertFalse(mission.estActive());
  }

  @Test
  void planifieeVersAnnulee() {
    Mission mission = missionEn(StatutMission.PLANIFIEE);

    mission.annuler(PLUS_TARD);

    assertEquals(StatutMission.ANNULEE, mission.getStatut());
    assertEquals(PLUS_TARD, mission.getModifieLe());
    assertNull(mission.getDateFin());
    assertFalse(mission.estActive());
  }

  @Test
  void enCoursVersAnnulee() {
    Mission mission = missionEn(StatutMission.EN_COURS);

    mission.annuler(PLUS_TARD);

    assertEquals(StatutMission.ANNULEE, mission.getStatut());
  }

  @Test
  void depuisPlanifieeOnNePeutPasTerminer() {
    verifierInterdites(StatutMission.PLANIFIEE, "terminer");
  }

  @Test
  void depuisEnCoursOnNePeutNiReplanifierNiRedemarrer() {
    verifierInterdites(StatutMission.EN_COURS, "planifier", "demarrer");
  }

  @Test
  void uneMissionTermineeNeChangePlus() {
    verifierInterdites(StatutMission.TERMINEE, "planifier", "demarrer", "terminer", "annuler");
  }

  @Test
  void uneMissionAnnuleeNeChangePlus() {
    verifierInterdites(StatutMission.ANNULEE, "planifier", "demarrer", "terminer", "annuler");
  }

  private static void verifierInterdites(StatutMission depart, String... actions) {
    for (String action : actions) {
      Mission mission = missionEn(depart);
      assertThrows(
          RegleMetierException.class,
          () -> ACTIONS.get(action).accept(mission),
          action + " depuis " + depart);
      assertEquals(depart, mission.getStatut(), action + " ne doit rien changer");
      assertEquals(MAINTENANT, mission.getModifieLe(), action + " ne doit rien changer");
    }
  }

  private static Mission missionEn(StatutMission statut) {
    return new Mission(1L, 2L, 100L, ADRESSE, DEMAIN, null, null, statut, MAINTENANT, MAINTENANT);
  }
}
