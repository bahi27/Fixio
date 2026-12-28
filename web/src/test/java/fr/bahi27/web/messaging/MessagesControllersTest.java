package fr.bahi27.web.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.application.messaging.MessagerieService;
import fr.bahi27.application.messaging.ModerationMessagesService;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.Role;
import fr.bahi27.web.common.FakeAudit;
import fr.bahi27.web.common.NotificationsMuettes;
import fr.bahi27.web.common.RequetesDeTest;
import fr.bahi27.web.mission.ScenarioMission;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

class MessagesControllersTest {

  private ScenarioMission scenario;
  private MessagesClientController client;
  private MessagesArtisanController artisan;
  private AdminMessagesController admin;
  private Long missionId;

  @BeforeEach
  void preparer() {
    scenario = new ScenarioMission();
    FakeMessageMissionRepository depot = new FakeMessageMissionRepository();
    MessagerieService service =
        new MessagerieService(
            depot,
            NotificationsMuettes.depot(),
            scenario.participation(),
            scenario.transaction,
            (qui, message) -> {});
    client = new MessagesClientController(service);
    artisan = new MessagesArtisanController(service);
    admin =
        new AdminMessagesController(
            new ModerationMessagesService(
                depot, NotificationsMuettes.depot(), new FakeAudit(), scenario.transaction));
    missionId = scenario.accepter();
  }

  @Test
  void le_message_ne_porte_ni_nom_ni_identifiant_de_compte() {
    assertThat(
            Arrays.stream(MessageReponse.class.getRecordComponents()).map(RecordComponent::getName))
        .containsExactly("id", "deMoi", "contenu", "creeLe", "masque", "signaleParMoi", "supprime");
  }

  @Test
  void chacun_lit_la_conversation_de_son_point_de_vue_sans_fuite() {
    client.ecrire(requeteClient(), missionId, new MessageRequete("Le code du portail est A12"));
    artisan.ecrire(requeteArtisan(), missionId, new MessageRequete("Bien recu"));

    String json =
        JsonMapper.builder()
            .build()
            .writeValueAsString(artisan.lire(requeteArtisan(), missionId, 0, 20));

    assertThat(json).contains("\"total\":2", "\"deMoi\":true", "\"deMoi\":false", "portail");
    assertThat(json)
        .doesNotContain(
            scenario.client.getPrenom(),
            scenario.client.getEmail(),
            scenario.client.getTelephone(),
            "auteurId",
            "missionId");
    assertThatThrownBy(() -> client.lire(requeteClient(), missionId, 0, 51))
        .isInstanceOf(RegleMetierException.class);
  }

  @Test
  void le_signalement_ne_se_voit_que_chez_celui_qui_signale_et_le_masque_cache_le_texte() {
    MessageReponse ecrit =
        artisan.ecrire(requeteArtisan(), missionId, new MessageRequete("Texte grossier"));

    MessageReponse signale = client.signaler(requeteClient(), missionId, ecrit.id());
    assertThat(signale.signaleParMoi()).isTrue();
    assertThat(
            artisan.lire(requeteArtisan(), missionId, 0, 20).elements().getFirst().signaleParMoi())
        .isFalse();
    assertThat(admin.listerSignales(0, 20).total()).isEqualTo(1);

    admin.masquer(RequetesDeTest.de(1L, Role.ADMIN), ecrit.id());

    MessageReponse lu = client.lire(requeteClient(), missionId, 0, 20).elements().getFirst();
    assertThat(lu.masque()).isTrue();
    assertThat(lu.contenu()).isNull();
    assertThat(admin.listerSignales(0, 20).total()).isZero();
    assertThatThrownBy(() -> admin.classer(RequetesDeTest.de(1L, Role.ADMIN), ecrit.id()))
        .isInstanceOf(RegleMetierException.class);
  }

  @Test
  void l_admin_classe_un_signalement_sans_suite() {
    MessageReponse ecrit = client.ecrire(requeteClient(), missionId, new MessageRequete("Bonjour"));
    artisan.signaler(requeteArtisan(), missionId, ecrit.id());

    MessageSignaleReponse classe = admin.classer(RequetesDeTest.de(1L, Role.ADMIN), ecrit.id());

    assertThat(classe.masque()).isFalse();
    assertThat(admin.listerSignales(0, 20).total()).isZero();
  }

  @Test
  void autrui_est_introuvable() {
    MockHttpServletRequest intrus = RequetesDeTest.de(scenario.autreClient.getId(), Role.CLIENT);
    assertThatThrownBy(() -> client.lire(intrus, missionId, 0, 20))
        .isInstanceOf(RessourceIntrouvableException.class);
    assertThatThrownBy(() -> client.ecrire(intrus, missionId, new MessageRequete("Hop")))
        .isInstanceOf(RessourceIntrouvableException.class);
  }

  private MockHttpServletRequest requeteClient() {
    return RequetesDeTest.de(scenario.client.getId(), Role.CLIENT);
  }

  private MockHttpServletRequest requeteArtisan() {
    return RequetesDeTest.de(scenario.artisan.getId(), Role.ARTISAN);
  }
}
