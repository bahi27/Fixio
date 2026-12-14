package fr.bahi27.application.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.mission.AdresseIntervention;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.request.StatutOffre;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MissionServiceTest {

  private ScenarioMission scenario;

  @BeforeEach
  void preparer() {
    scenario = new ScenarioMission();
  }

  @Test
  void accepter_cree_la_mission_au_prix_de_l_offre_avec_l_adresse_complete() {
    MissionCreee creee =
        scenario.missionService.creerDepuisAcceptation(
            scenario.client.getId(), scenario.demandeId, scenario.offreId);

    Mission mission = scenario.missions.trouverParOffre(scenario.offreId).orElseThrow();
    assertEquals(creee.mission().getId(), mission.getId());
    assertEquals(StatutMission.PLANIFIEE, mission.getStatut());
    assertEquals(45_000L, mission.getPrixFinalCentimes());
    assertEquals(
        new AdresseIntervention("12 rue des Lilas", "69001", "Lyon", "France"),
        mission.getAdresse());
    assertEquals(
        StatutOffre.ACCEPTEE,
        scenario.offres.trouverParId(scenario.offreId).orElseThrow().getStatut());
  }

  @Test
  void l_artisan_n_est_prevenu_que_si_son_adresse_est_confirmee() {
    scenario.artisan.confirmerEmail(Instant.now());
    scenario.utilisateurs.sauvegarder(scenario.artisan);

    Long missionId = scenario.accepter();

    assertEquals("artisan@exemple.fr", scenario.courriel.dernier().destinataire());
    assertEquals(1, scenario.courriel.envoyes().size());
    assertTrue(
        scenario.courriel.dernier().corps().contains("/artisan/missions/" + missionId + "\n"));
  }

  @Test
  void une_adresse_supprimee_apres_la_publication_est_quand_meme_copiee() {
    scenario.adresseService.supprimer(scenario.client.getId(), scenario.adresseId);

    Long missionId = scenario.accepter();

    assertEquals(
        "12 rue des Lilas",
        scenario.missions.trouverParId(missionId).orElseThrow().getAdresse().rue());
  }

  @Test
  void une_acceptation_refusee_ne_cree_aucune_mission() {
    assertThrows(
        RessourceIntrouvableException.class,
        () ->
            scenario.missionService.creerDepuisAcceptation(
                scenario.autreClient.getId(), scenario.demandeId, scenario.offreId));
    assertTrue(scenario.missions.trouverParOffre(scenario.offreId).isEmpty());
  }

  @Test
  void une_seconde_acceptation_ne_cree_pas_de_seconde_mission() {
    scenario.accepter();

    assertThrows(
        RegleMetierException.class,
        () ->
            scenario.missionService.creerDepuisAcceptation(
                scenario.client.getId(), scenario.demandeId, scenario.autreOffreId));
    assertTrue(scenario.missions.trouverParOffre(scenario.autreOffreId).isEmpty());
  }
}
