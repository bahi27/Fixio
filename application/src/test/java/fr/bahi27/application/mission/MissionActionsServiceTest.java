package fr.bahi27.application.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.request.StatutOffre;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** Les artisans du scenario ne sont pas verifies : aucune action ne l'exige. */
class MissionActionsServiceTest {

  private static final Instant DEMAIN = Instant.now().plus(Duration.ofDays(1));

  private ScenarioMission scenario;
  private MissionArtisanService artisanService;
  private Long artisan;
  private Long client;
  private Long missionId;

  @BeforeEach
  void preparer() {
    scenario = new ScenarioMission();
    artisanService = scenario.artisanService;
    artisan = scenario.artisan.getId();
    client = scenario.client.getId();
    missionId = scenario.accepter();
  }

  @Test
  void l_artisan_planifie_demarre_et_termine_et_la_demande_est_terminee() {
    assertEquals(DEMAIN, artisanService.planifier(artisan, missionId, DEMAIN).getDatePlanifiee());
    assertEquals(StatutMission.EN_COURS, artisanService.demarrer(artisan, missionId).getStatut());
    assertEquals(StatutDemande.ATTRIBUEE, statutDemande());

    assertEquals(StatutMission.TERMINEE, artisanService.terminer(artisan, missionId).getStatut());
    assertEquals(StatutDemande.TERMINEE, statutDemande());
    assertEquals(StatutMission.TERMINEE, statutMission());
  }

  @Test
  void terminer_ouvre_une_seule_transaction() {
    artisanService.planifier(artisan, missionId, DEMAIN);
    artisanService.demarrer(artisan, missionId);
    int avant = scenario.transaction.nombreAppels();

    artisanService.terminer(artisan, missionId);

    assertEquals(avant + 1, scenario.transaction.nombreAppels());
  }

  @Test
  void demarrer_sans_date_est_refuse() {
    assertThrows(RegleMetierException.class, () -> artisanService.demarrer(artisan, missionId));
    assertEquals(StatutMission.PLANIFIEE, statutMission());
  }

  @Test
  void le_client_annule_avant_le_demarrage_et_l_offre_reste_acceptee() {
    scenario.clientService.annuler(client, missionId);

    assertEquals(StatutMission.ANNULEE, statutMission());
    assertEquals(StatutDemande.ANNULEE, statutDemande());
    assertEquals(
        StatutOffre.ACCEPTEE,
        scenario.offres.trouverParId(scenario.offreId).orElseThrow().getStatut());
  }

  @Test
  void le_client_ne_peut_plus_annuler_une_mission_commencee_mais_l_artisan_oui() {
    artisanService.planifier(artisan, missionId, DEMAIN);
    artisanService.demarrer(artisan, missionId);

    assertThrows(
        RegleMetierException.class, () -> scenario.clientService.annuler(client, missionId));
    assertEquals(StatutMission.EN_COURS, statutMission());

    artisanService.annuler(artisan, missionId);
    assertEquals(StatutMission.ANNULEE, statutMission());
    assertEquals(StatutDemande.ANNULEE, statutDemande());
  }

  @Test
  void une_mission_annulee_refuse_toute_action() {
    artisanService.annuler(artisan, missionId);

    for (Executable action : actionsDe(artisan, missionId)) {
      assertThrows(RegleMetierException.class, action);
    }
    assertThrows(
        RegleMetierException.class, () -> scenario.clientService.annuler(client, missionId));
  }

  @Test
  void la_mission_d_autrui_ou_absente_est_introuvable() {
    Long sansProfil = scenario.autreClient.getId();
    for (Long intrus : List.of(scenario.autreArtisan.getId(), client, sansProfil)) {
      for (Executable action : actionsDe(intrus, missionId)) {
        assertThrows(RessourceIntrouvableException.class, action);
      }
    }
    for (Executable action : actionsDe(artisan, 999L)) {
      assertThrows(RessourceIntrouvableException.class, action);
    }
    for (Long intrus : List.of(scenario.autreClient.getId(), artisan)) {
      assertThrows(
          RessourceIntrouvableException.class,
          () -> scenario.clientService.annuler(intrus, missionId));
    }
    assertThrows(
        RessourceIntrouvableException.class, () -> scenario.clientService.annuler(client, 999L));
    assertEquals(StatutMission.PLANIFIEE, statutMission());
  }

  private List<Executable> actionsDe(Long utilisateurId, Long id) {
    return List.of(
        () -> artisanService.planifier(utilisateurId, id, DEMAIN),
        () -> artisanService.demarrer(utilisateurId, id),
        () -> artisanService.terminer(utilisateurId, id),
        () -> artisanService.annuler(utilisateurId, id));
  }

  private StatutMission statutMission() {
    return scenario.missions.trouverParId(missionId).orElseThrow().getStatut();
  }

  private StatutDemande statutDemande() {
    return scenario.demandes.trouverParId(scenario.demandeId).orElseThrow().getStatut();
  }
}
