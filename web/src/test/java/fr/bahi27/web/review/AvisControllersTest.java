package fr.bahi27.web.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.application.review.AvisService;
import fr.bahi27.application.review.ModerationAvisService;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.Role;
import fr.bahi27.web.common.FakeAudit;
import fr.bahi27.web.common.NotificationsMuettes;
import fr.bahi27.web.common.RequetesDeTest;
import fr.bahi27.web.mission.ScenarioMission;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

class AvisControllersTest {

  private ScenarioMission scenario;
  private FakeAudit audit;
  private AvisClientController client;
  private AvisArtisanController artisan;
  private AdminAvisController admin;
  private Long missionId;

  @BeforeEach
  void preparer() {
    scenario = new ScenarioMission();
    audit = new FakeAudit();
    FakeAvisRepository avis = new FakeAvisRepository();
    AvisService service =
        new AvisService(
            avis,
            scenario.profils,
            scenario.participation(),
            scenario.transaction,
            NotificationsMuettes.pour(scenario.utilisateurs, scenario.profils));
    client = new AvisClientController(service);
    artisan = new AvisArtisanController(service);
    admin =
        new AdminAvisController(
            new ModerationAvisService(avis, service, audit, scenario.transaction));
    missionId = scenario.accepter();
  }

  @Test
  void le_client_donne_puis_relit_son_avis_sur_une_mission_terminee() {
    assertThat(client.consulter(requeteClient(), missionId).avis()).isNull();
    assertThatThrownBy(() -> deposer(5, "Bien")).isInstanceOf(RegleMetierException.class);
    terminer();

    AvisReponse depose = deposer(5, "Rapide et propre");

    assertThat(depose.note()).isEqualTo(5);
    assertThat(client.consulter(requeteClient(), missionId).avis()).isEqualTo(depose);
    assertThatThrownBy(() -> deposer(4, null)).isInstanceOf(RegleMetierException.class);
  }

  @Test
  void la_mission_d_autrui_est_introuvable() {
    terminer();
    MockHttpServletRequest intrus = RequetesDeTest.de(scenario.autreClient.getId(), Role.CLIENT);
    assertThatThrownBy(() -> client.consulter(intrus, missionId))
        .isInstanceOf(RessourceIntrouvableException.class);
    assertThatThrownBy(() -> client.deposer(intrus, missionId, new AvisRequete(5, null)))
        .isInstanceOf(RessourceIntrouvableException.class);
  }

  @Test
  void l_artisan_lit_ses_avis_sans_rien_savoir_du_client() {
    terminer();
    deposer(4, "Ponctuel");
    String json =
        JsonMapper.builder()
            .build()
            .writeValueAsString(
                artisan.lister(RequetesDeTest.de(scenario.artisan.getId(), Role.ARTISAN), 0, 20));

    assertThat(json).contains("\"total\":1", "\"note\":4", "Ponctuel");
    assertThat(json)
        .doesNotContain(
            "clientId", scenario.client.getPrenom(), scenario.client.getEmail(), "telephone");
    assertThatThrownBy(
            () -> artisan.lister(RequetesDeTest.de(scenario.artisan.getId(), Role.ARTISAN), 0, 51))
        .isInstanceOf(RegleMetierException.class);
  }

  @Test
  void l_admin_masque_un_avis_et_le_journal_le_note() {
    terminer();
    AvisReponse depose = deposer(1, "Grossier");

    AvisAdminReponse masque = admin.masquer(RequetesDeTest.de(1L, Role.ADMIN), depose.id());

    assertThat(masque.masque()).isTrue();
    assertThat(admin.lister(0, 20).elements())
        .extracting(AvisAdminReponse::masque)
        .containsExactly(true);
    assertThat(audit.evenements().getFirst().action()).isEqualTo(ActionAudit.AVIS_MASQUE);
    assertThatThrownBy(() -> admin.masquer(RequetesDeTest.de(1L, Role.ADMIN), 999L))
        .isInstanceOf(RessourceIntrouvableException.class);
  }

  private AvisReponse deposer(int note, String commentaire) {
    return client.deposer(requeteClient(), missionId, new AvisRequete(note, commentaire));
  }

  private MockHttpServletRequest requeteClient() {
    return RequetesDeTest.de(scenario.client.getId(), Role.CLIENT);
  }

  private void terminer() {
    Long artisanId = scenario.artisan.getId();
    scenario.artisanService.planifier(artisanId, missionId, Instant.now().plusSeconds(3600));
    scenario.artisanService.demarrer(artisanId, missionId);
    scenario.artisanService.terminer(artisanId, missionId);
  }
}
