package fr.bahi27.application.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.StatutMission;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Le client paie l'artisan directement : chacun declare seulement sa part. */
class PaiementDirectServiceTest {

  private ScenarioMission scenario;
  private Long artisan;
  private Long client;
  private Long missionId;

  @BeforeEach
  void terminerUneMission() {
    scenario = new ScenarioMission();
    artisan = scenario.artisan.getId();
    client = scenario.client.getId();
    missionId = scenario.accepter();
    scenario.artisanService.planifier(artisan, missionId, Instant.now().plus(Duration.ofDays(1)));
    scenario.artisanService.demarrer(artisan, missionId);
    scenario.artisanService.terminer(artisan, missionId);
  }

  @Test
  void le_client_declare_avoir_paye_puis_l_annule_sans_toucher_a_la_mission() {
    Mission declaree = scenario.clientService.declarerPaiementEnvoye(client, missionId, true);
    assertNotNull(declaree.getPaiementEnvoyeLe());
    assertNull(declaree.getPaiementRecuLe());

    Mission annulee = scenario.clientService.declarerPaiementEnvoye(client, missionId, false);
    assertNull(annulee.getPaiementEnvoyeLe());
    assertEquals(StatutMission.TERMINEE, annulee.getStatut());
  }

  @Test
  void l_artisan_declare_avoir_recu_le_paiement() {
    Mission declaree = scenario.artisanService.declarerPaiementRecu(artisan, missionId, true);

    assertNotNull(declaree.getPaiementRecuLe());
    assertNull(declaree.getPaiementEnvoyeLe());
  }

  @Test
  void personne_ne_declare_pour_une_mission_qui_n_est_pas_la_sienne() {
    assertThrows(
        RessourceIntrouvableException.class,
        () -> scenario.clientService.declarerPaiementEnvoye(artisan, missionId, true));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> scenario.artisanService.declarerPaiementRecu(client, missionId, true));
  }
}
