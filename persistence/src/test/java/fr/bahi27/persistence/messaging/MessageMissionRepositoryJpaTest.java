package fr.bahi27.persistence.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.messaging.MessageMission;
import fr.bahi27.persistence.MissionsDeTest;
import fr.bahi27.persistence.MissionsDeTest.MissionCreee;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(classes = PersistenceTestConfiguration.class)
@Testcontainers
class MessageMissionRepositoryJpaTest {

  private static final Instant MAINTENANT = Instant.now().truncatedTo(ChronoUnit.MICROS);
  private static final PageRequete PAGE = new PageRequete(0, 20);

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private MessageMissionRepositoryJpa repository;
  @Autowired private JdbcTemplate jdbcTemplate;

  private MissionCreee mission;

  @BeforeEach
  void preparer() {
    MissionsDeTest missions = new MissionsDeTest(jdbcTemplate);
    missions.vider("message_mission");
    mission = missions.creer("PLANIFIEE");
  }

  @Test
  void laConversationSeLitDuPlusRecentAuPlusAncien() {
    ecrire(mission.clientId(), "Bonjour", 0);
    ecrire(mission.artisanId(), "Bonjour, je passe demain", 1);

    var page = repository.trouverParMission(mission.missionId(), PAGE);

    assertThat(page.total()).isEqualTo(2);
    assertThat(page.elements())
        .extracting(MessageMission::getContenu)
        .containsExactly("Bonjour, je passe demain", "Bonjour");
    assertThat(page.elements().getFirst().getCreeLe()).isEqualTo(MAINTENANT.plusSeconds(1));
    assertThat(repository.trouverParMission(-1L, PAGE).total()).isZero();
    assertThat(repository.trouverParAuteur(mission.clientId())).hasSize(1);
  }

  @Test
  void plusieursMessagesSontLusDUnCoupParLeurIdentifiant() {
    MessageMission premier = ecrire(mission.clientId(), "Bonjour", 0);
    MessageMission second = ecrire(mission.artisanId(), "Je passe demain", 1);

    assertThat(repository.trouverParIds(List.of(premier.getId(), second.getId(), -1L)))
        .extracting(MessageMission::getContenu)
        .containsExactlyInAnyOrder("Bonjour", "Je passe demain");
  }

  @Test
  void laFileDeModerationNeGardeQueLesSignalementsOuverts() {
    MessageMission signale = ecrire(mission.artisanId(), "Message douteux", 0);
    MessageMission classe = ecrire(mission.artisanId(), "Message correct", 1);
    MessageMission masque = ecrire(mission.artisanId(), "Message grossier", 2);
    for (MessageMission message : new MessageMission[] {signale, classe, masque}) {
      message.signaler(mission.clientId(), MAINTENANT);
    }
    classe.classer(MAINTENANT.plusSeconds(5));
    masque.masquer(MAINTENANT.plusSeconds(5));
    for (MessageMission message : new MessageMission[] {signale, classe, masque}) {
      repository.sauvegarder(message);
    }

    var file = repository.trouverEnAttenteDeModeration(PAGE);

    assertThat(file.elements()).extracting(MessageMission::getId).containsExactly(signale.getId());
    MessageMission relu = repository.trouverParId(masque.getId()).orElseThrow();
    assertThat(relu.estMasque()).isTrue();
    assertThat(relu.getSignaleLe()).isEqualTo(MAINTENANT);
  }

  @Test
  void laBaseRefuseUnMessageVideOuSansMission() {
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "INSERT INTO message_mission (mission_id, auteur_id, contenu, cree_le)"
                        + " VALUES (?, ?, '', now())",
                    mission.missionId(),
                    mission.clientId()))
        .hasMessageContaining("ck_message_contenu");
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "INSERT INTO message_mission (mission_id, auteur_id, contenu, cree_le)"
                        + " VALUES (-1, ?, 'a', now())",
                    mission.clientId()))
        .hasMessageContaining("fk_message_mission");
  }

  @Test
  void unMessageSupprimeEstReluSupprimeEtSansSonTexte() {
    MessageMission ecrit = ecrire(mission.clientId(), "A effacer", 0);
    ecrit.supprimer(mission.clientId(), MAINTENANT.plusSeconds(1));
    repository.sauvegarder(ecrit);

    MessageMission relu = repository.trouverParId(ecrit.getId()).orElseThrow();

    assertThat(relu.getSupprimeLe()).isEqualTo(MAINTENANT.plusSeconds(1));
    assertThat(relu.getContenu()).isEqualTo(MessageMission.CONTENU_SUPPRIME);
  }

  private MessageMission ecrire(Long auteur, String texte, int secondes) {
    return repository.sauvegarder(
        MessageMission.ecrire(
            mission.missionId(), auteur, texte, MAINTENANT.plusSeconds(secondes)));
  }
}
