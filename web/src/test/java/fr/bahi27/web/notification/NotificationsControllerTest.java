package fr.bahi27.web.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.application.notification.CentreNotificationsService;
import fr.bahi27.application.notification.DetailsNotifications;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.NotificationRepository;
import fr.bahi27.domain.notification.PreferencesNotification;
import fr.bahi27.domain.notification.PreferencesNotificationRepository;
import fr.bahi27.domain.notification.TypeNotification;
import fr.bahi27.domain.user.Role;
import fr.bahi27.web.common.RequetesDeTest;
import fr.bahi27.web.messaging.FakeMessageMissionRepository;
import fr.bahi27.web.mission.ScenarioMission;
import fr.bahi27.web.request.TransactionDirecte;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class NotificationsControllerTest {

  private final List<Notification> enBase = new ArrayList<>();
  private final ScenarioMission scenario = new ScenarioMission();
  private NotificationsController controller;

  @BeforeEach
  void preparer() {
    controller =
        new NotificationsController(
            new CentreNotificationsService(
                new NotificationsEnMemoire(),
                new DetailsNotifications(
                    new FakeMessageMissionRepository(),
                    scenario.missions,
                    scenario.offres,
                    scenario.demandes,
                    scenario.profils),
                new PreferencesEnMemoire(),
                new TransactionDirecte()));
    enBase.add(new Notification(1L, 10L, TypeNotification.NOUVELLE_OFFRE, 5L, Instant.now(), null));
    enBase.add(
        new Notification(2L, 10L, TypeNotification.NOUVEAU_MESSAGE, 7L, Instant.now(), null));
    enBase.add(new Notification(3L, 20L, TypeNotification.NOUVEL_AVIS, 1L, Instant.now(), null));
  }

  @Test
  void la_liste_et_la_pastille_ne_montrent_que_les_siennes() {
    assertThat(controller.lister(moi(), 0, 20).total()).isEqualTo(2);
    assertThat(controller.compterNonLues(moi()).nombre()).isEqualTo(2);

    assertThat(controller.marquerLue(moi(), 1L).lue()).isTrue();
    assertThat(controller.compterNonLues(moi()).nombre()).isEqualTo(1);
    controller.toutMarquerLu(moi());
    assertThat(controller.compterNonLues(moi()).nombre()).isZero();
    assertThat(controller.compterNonLues(RequetesDeTest.de(20L, Role.ARTISAN)).nombre())
        .isEqualTo(1);
  }

  @Test
  void la_notification_d_autrui_est_introuvable_et_la_pagination_bornee() {
    assertThatThrownBy(() -> controller.marquerLue(moi(), 3L))
        .isInstanceOf(RessourceIntrouvableException.class);
    assertThatThrownBy(() -> controller.lister(moi(), 0, 51))
        .isInstanceOf(RegleMetierException.class);
  }

  @Test
  void les_choix_d_emails_partent_tous_actives() {
    assertThat(controller.lirePreferences(moi()))
        .isEqualTo(new PreferencesReponse(true, true, true));

    PreferencesReponse choisis =
        controller.choisir(moi(), new PreferencesRequete(true, false, true));

    assertThat(choisis).isEqualTo(new PreferencesReponse(true, false, true));
    assertThat(controller.lirePreferences(moi())).isEqualTo(choisis);
  }

  private static MockHttpServletRequest moi() {
    return RequetesDeTest.de(10L, Role.CLIENT);
  }

  private final class NotificationsEnMemoire implements NotificationRepository {

    @Override
    public Notification sauvegarder(Notification notification) {
      return notification;
    }

    @Override
    public Optional<Notification> trouverParId(Long id) {
      return enBase.stream().filter(n -> n.getId().equals(id)).findFirst();
    }

    @Override
    public PageResultat<Notification> trouverParUtilisateur(Long utilisateurId, PageRequete page) {
      List<Notification> siennes = siennes(utilisateurId);
      return new PageResultat<>(siennes, siennes.size());
    }

    @Override
    public long compterNonLues(Long utilisateurId) {
      return siennes(utilisateurId).stream().filter(n -> !n.estLue()).count();
    }

    @Override
    public boolean existeNonLue(Long utilisateurId, TypeNotification type, Long cibleId) {
      return false;
    }

    @Override
    public void marquerToutesLues(Long utilisateurId, Instant maintenant) {
      siennes(utilisateurId).forEach(n -> n.marquerLue(maintenant));
    }

    @Override
    public void supprimerParObjet(TypeNotification type, Long objetId) {
      enBase.removeIf(n -> n.getType() == type && objetId.equals(n.getObjetId()));
    }

    @Override
    public void supprimerParUtilisateur(Long utilisateurId) {
      enBase.removeIf(n -> n.getUtilisateurId().equals(utilisateurId));
    }

    private List<Notification> siennes(Long utilisateurId) {
      return enBase.stream()
          .filter(n -> n.getUtilisateurId().equals(utilisateurId))
          .sorted(Comparator.comparing(Notification::getId).reversed())
          .toList();
    }
  }

  private static final class PreferencesEnMemoire implements PreferencesNotificationRepository {

    private final Map<Long, PreferencesNotification> parCompte = new HashMap<>();

    @Override
    public Optional<PreferencesNotification> trouverParUtilisateur(Long utilisateurId) {
      return Optional.ofNullable(parCompte.get(utilisateurId));
    }

    @Override
    public PreferencesNotification sauvegarder(PreferencesNotification preferences) {
      parCompte.put(preferences.getUtilisateurId(), preferences);
      return preferences;
    }

    @Override
    public void supprimerParUtilisateur(Long utilisateurId) {
      parCompte.remove(utilisateurId);
    }
  }
}
