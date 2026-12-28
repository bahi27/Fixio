package fr.bahi27.persistence.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.notification.CategorieNotification;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.PreferencesNotification;
import fr.bahi27.domain.notification.TypeNotification;
import fr.bahi27.persistence.MissionsDeTest;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
class NotificationRepositoryJpaTest {

  private static final Instant MAINTENANT = Instant.now().truncatedTo(ChronoUnit.MICROS);

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private NotificationRepositoryJpa notifications;
  @Autowired private PreferencesNotificationRepositoryJpa preferences;
  @Autowired private JdbcTemplate jdbcTemplate;

  private Long moi;
  private Long autre;

  @BeforeEach
  void preparer() {
    MissionsDeTest comptes = new MissionsDeTest(jdbcTemplate);
    comptes.vider("notification", "preference_notification");
    moi = comptes.utilisateur("CLIENT");
    autre = comptes.utilisateur("CLIENT");
  }

  @Test
  void laListeCommenceParLaPlusRecenteEtLaPastilleCompteLesNonLues() {
    notifier(moi, TypeNotification.NOUVELLE_OFFRE, 5L, 0);
    Notification message = notifier(moi, TypeNotification.NOUVEAU_MESSAGE, 7L, 1);
    notifier(autre, TypeNotification.NOUVELLE_OFFRE, 5L, 0);

    var page = notifications.trouverParUtilisateur(moi, new PageRequete(0, 20));

    assertThat(page.elements())
        .extracting(Notification::getType)
        .containsExactly(TypeNotification.NOUVEAU_MESSAGE, TypeNotification.NOUVELLE_OFFRE);
    assertThat(notifications.compterNonLues(moi)).isEqualTo(2);
    assertThat(notifications.existeNonLue(moi, TypeNotification.NOUVEAU_MESSAGE, 7L)).isTrue();
    assertThat(notifications.existeNonLue(moi, TypeNotification.NOUVEAU_MESSAGE, 8L)).isFalse();

    message.marquerLue(MAINTENANT.plusSeconds(5));
    notifications.sauvegarder(message);
    assertThat(notifications.trouverParId(message.getId()).orElseThrow().getLueLe())
        .isEqualTo(MAINTENANT.plusSeconds(5));
    notifications.marquerToutesLues(moi, MAINTENANT.plusSeconds(9));
    assertThat(notifications.compterNonLues(moi)).isZero();
    assertThat(notifications.compterNonLues(autre)).isEqualTo(1);
  }

  @Test
  void laSuppressionDuCompteEffaceSesNotificationsEtSesChoix() {
    notifier(moi, TypeNotification.NOUVELLE_OFFRE, 5L, 0);
    preferences.sauvegarder(new PreferencesNotification(moi, true, false, true, MAINTENANT));

    notifications.supprimerParUtilisateur(moi);
    preferences.supprimerParUtilisateur(moi);
    preferences.supprimerParUtilisateur(autre);

    assertThat(notifications.compterNonLues(moi)).isZero();
    assertThat(preferences.trouverParUtilisateur(moi)).isEmpty();
  }

  @Test
  void lesChoixDEmailsSontRelusPuisModifies() {
    assertThat(preferences.trouverParUtilisateur(moi)).isEmpty();
    preferences.sauvegarder(new PreferencesNotification(moi, true, false, true, MAINTENANT));
    PreferencesNotification relues = preferences.trouverParUtilisateur(moi).orElseThrow();
    assertThat(relues.accepteCourriel(CategorieNotification.MESSAGES)).isFalse();

    relues.choisir(false, true, true, MAINTENANT.plusSeconds(1));
    preferences.sauvegarder(relues);

    PreferencesNotification modifiees = preferences.trouverParUtilisateur(moi).orElseThrow();
    assertThat(modifiees.accepteCourriel(CategorieNotification.OFFRES)).isFalse();
    assertThat(modifiees.accepteCourriel(CategorieNotification.MESSAGES)).isTrue();
    assertThat(modifiees.getModifieLe()).isEqualTo(MAINTENANT.plusSeconds(1));
  }

  @Test
  void lObjetEstGardeEtSaSuppressionEmporteSesNotificationsSeulement() {
    TypeNotification message = TypeNotification.NOUVEAU_MESSAGE;
    notifications.sauvegarder(Notification.nouvelle(moi, message, 7L, 40L, MAINTENANT));
    notifications.sauvegarder(Notification.nouvelle(moi, message, 7L, 41L, MAINTENANT));
    notifications.sauvegarder(
        Notification.nouvelle(moi, TypeNotification.NOUVELLE_OFFRE, 5L, 40L, MAINTENANT));

    notifications.supprimerParObjet(message, 40L);

    assertThat(notifications.trouverParUtilisateur(moi, new PageRequete(0, 20)).elements())
        .extracting(Notification::getType, Notification::getObjetId)
        .containsExactlyInAnyOrder(
            tuple(message, 41L), tuple(TypeNotification.NOUVELLE_OFFRE, 40L));
  }

  @Test
  void laBaseRefuseUnTypeInconnu() {
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "INSERT INTO notification (utilisateur_id, type, cible_id, cree_le)"
                        + " VALUES (?, 'INCONNU', 1, now())",
                    moi))
        .hasMessageContaining("ck_notification_type");
  }

  private Notification notifier(Long qui, TypeNotification type, Long cible, int secondes) {
    return notifications.sauvegarder(
        Notification.nouvelle(qui, type, cible, MAINTENANT.plusSeconds(secondes)));
  }
}
