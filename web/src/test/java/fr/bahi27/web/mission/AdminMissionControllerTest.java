package fr.bahi27.web.mission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.application.mission.AdministrationMissionService;
import fr.bahi27.application.mission.ReglesPaiement;
import fr.bahi27.application.request.AttributionService;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.user.Role;
import fr.bahi27.web.common.FakeAudit;
import fr.bahi27.web.common.NotificationsMuettes;
import fr.bahi27.web.common.RequetesDeTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

class AdminMissionControllerTest {

  private ScenarioMission scenario;
  private FakeAudit audit;
  private AdminMissionController controller;
  private MockHttpServletRequest requeteAdmin;
  private Long missionId;

  @BeforeEach
  void preparer() {
    scenario = new ScenarioMission();
    audit = new FakeAudit();
    controller =
        new AdminMissionController(
            new AdministrationMissionService(
                scenario.missions,
                new AttributionService(scenario.demandes, scenario.offres),
                audit,
                scenario.transaction,
                NotificationsMuettes.pour(scenario.utilisateurs, scenario.profils),
                ReglesPaiement.AUCUNE));
    requeteAdmin = RequetesDeTest.de(1L, Role.ADMIN);
    missionId = scenario.accepter();
  }

  @Test
  void annule_avec_motif_visible_du_client_et_de_l_artisan() {
    MissionReponse reponse =
        controller.annuler(requeteAdmin, missionId, new AnnulationMissionRequete("Litige ouvert"));

    assertThat(reponse.statut()).isEqualTo(StatutMission.ANNULEE);
    assertThat(reponse.motifAnnulation()).isEqualTo("Litige ouvert");
    assertThat(
            scenario
                .clientService
                .consulterSienne(scenario.client.getId(), missionId)
                .mission()
                .getMotifAnnulation())
        .isEqualTo("Litige ouvert");
    assertThat(scenario.demandes.trouverParId(scenario.demandeId).orElseThrow().getStatut())
        .isEqualTo(StatutDemande.ANNULEE);
    assertThat(audit.evenements().getFirst().action()).isEqualTo(ActionAudit.MISSION_ANNULEE);
    assertThat(audit.evenements().getFirst().adresseIp()).isEqualTo("192.0.2.1");
  }

  @Test
  void liste_filtree_sans_rue_ni_coordonnees() {
    String json =
        JsonMapper.builder()
            .build()
            .writeValueAsString(controller.lister(StatutMission.PLANIFIEE, null, 0, 20));

    assertThat(json).contains("\"total\":1", "\"ville\":\"Lyon\"");
    assertThat(json).doesNotContain("rue des Lilas", "telephone", "prenom", "email", "@");
  }

  @Test
  void erreurs() {
    assertThatThrownBy(
            () -> controller.annuler(requeteAdmin, 999L, new AnnulationMissionRequete("Motif ok")))
        .isInstanceOf(RessourceIntrouvableException.class);
    assertThatThrownBy(() -> controller.lister(null, null, 0, 51))
        .isInstanceOf(RegleMetierException.class);
  }
}
