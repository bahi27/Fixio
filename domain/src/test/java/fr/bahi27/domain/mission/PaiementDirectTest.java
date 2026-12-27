package fr.bahi27.domain.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PaiementDirectTest {

  private static final Instant MAINTENANT = Instant.parse("2026-06-01T10:00:00Z");
  private static final AdresseIntervention ADRESSE =
      new AdresseIntervention("12 rue des Lilas", "75011", "Paris", "France");

  private static Mission terminee() {
    Mission mission = new Mission(7L, 50_000L, ADRESSE, MAINTENANT);
    mission.planifier(MAINTENANT.plus(Duration.ofDays(1)), MAINTENANT);
    mission.demarrer(MAINTENANT);
    mission.terminer(MAINTENANT);
    return mission;
  }

  @Test
  void le_client_declare_avoir_paye_puis_peut_l_annuler() {
    Mission mission = terminee();

    mission.declarerPaiementEnvoye(true, MAINTENANT);
    assertEquals(MAINTENANT, mission.getPaiementEnvoyeLe());

    mission.declarerPaiementEnvoye(false, MAINTENANT);
    assertNull(mission.getPaiementEnvoyeLe());
  }

  @Test
  void la_declaration_de_l_un_ne_touche_pas_celle_de_l_autre() {
    Mission mission = terminee();

    mission.declarerPaiementRecu(true, MAINTENANT);

    assertEquals(MAINTENANT, mission.getPaiementRecuLe());
    assertNull(mission.getPaiementEnvoyeLe());
    assertEquals(StatutMission.TERMINEE, mission.getStatut());
  }

  @Test
  void le_paiement_ne_se_declare_qu_apres_la_fin_de_la_mission() {
    Mission mission = new Mission(7L, 50_000L, ADRESSE, MAINTENANT);

    assertThrows(
        RegleMetierException.class, () -> mission.declarerPaiementEnvoye(true, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> mission.declarerPaiementRecu(true, MAINTENANT));
  }
}
