package fr.bahi27.application.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.catalog.FakeProfilArtisanRepository;
import fr.bahi27.application.messaging.FakeMessageMissionRepository;
import fr.bahi27.application.mission.ScenarioMission;
import fr.bahi27.application.request.TransactionDirecte;
import fr.bahi27.application.user.FakeUtilisateurRepository;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.notification.CategorieNotification;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.NotificationRepository;
import fr.bahi27.domain.notification.TypeNotification;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Notifications dans l'interface, choix des emails et centre de notifications. */
class NotificationsInterfaceTest {

  private final FakeUtilisateurRepository utilisateurs = new FakeUtilisateurRepository();
  private final FakeProfilArtisanRepository profils = new FakeProfilArtisanRepository();
  private final FakeNotificationRepository notifications = new FakeNotificationRepository();
  private final FakePreferencesNotificationRepository preferences =
      new FakePreferencesNotificationRepository();
  private final FauxCourriel courriel = new FauxCourriel();
  private final NotificationService service =
      new NotificationService(
          utilisateurs, profils, notifications, preferences, courriel, NotificationsDeTest.LIENS);
  private final ScenarioMission scenario = new ScenarioMission();
  private final CentreNotificationsService centre =
      new CentreNotificationsService(
          notifications,
          new DetailsNotifications(
              new FakeMessageMissionRepository(),
              scenario.missions,
              scenario.offres,
              scenario.demandes,
              scenario.profils),
          preferences,
          new TransactionDirecte());

  @Test
  void chaque_evenement_cree_une_notification_et_un_email_avec_le_bon_lien() {
    Utilisateur client = utilisateur(Role.CLIENT, true);
    Utilisateur artisan = utilisateur(Role.ARTISAN, true);
    Long profil =
        profils
            .sauvegarder(
                new ProfilArtisan(artisan.getId(), "Plomberie", "73282932000074", "Lyon", null))
            .getId();

    service.missionModifiee(client.getId(), TypeNotification.MISSION_PLANIFIEE, 7L);
    service.missionModifieePourArtisan(profil, TypeNotification.MISSION_ANNULEE, 7L);
    service.nouvelAvis(profil, 3L);

    assertEquals(
        TypeNotification.MISSION_PLANIFIEE,
        notifications.pour(client.getId()).getFirst().getType());
    assertEquals(2, notifications.pour(artisan.getId()).size());
    List<String> corps = courriel.envoyes().stream().map(m -> m.corps()).toList();
    assertTrue(corps.get(0).contains("https://site.test/missions/7"));
    assertTrue(corps.get(1).contains("https://site.test/artisan/missions/7"));
    assertTrue(corps.get(2).contains("https://site.test/artisan/profil"));
    assertTrue(corps.stream().allMatch(c -> c.contains("https://site.test/compte")));
  }

  @Test
  void un_email_par_conversation_tant_que_le_message_n_est_pas_lu() {
    Utilisateur client = utilisateur(Role.CLIENT, true);

    service.nouveauMessage(client.getId(), 7L, 1L);
    service.nouveauMessage(client.getId(), 7L, 1L);
    service.nouveauMessage(client.getId(), 8L, 1L);

    assertEquals(3, notifications.pour(client.getId()).size());
    assertEquals(2, courriel.envoyes().size());
    centre.toutMarquerLu(client.getId());
    service.nouveauMessage(client.getId(), 7L, 1L);
    assertEquals(3, courriel.envoyes().size());
  }

  @Test
  void les_preferences_coupent_l_email_mais_jamais_la_notification() {
    Utilisateur client = utilisateur(Role.CLIENT, true);
    assertTrue(
        centre.lirePreferences(client.getId()).accepteCourriel(CategorieNotification.OFFRES));

    centre.choisir(client.getId(), false, true, true);
    service.nouvelleOffre(client.getId(), 5L, 1L);

    assertTrue(courriel.envoyes().isEmpty());
    assertEquals(1, centre.compterNonLues(client.getId()));
    assertFalse(
        centre.lirePreferences(client.getId()).accepteCourriel(CategorieNotification.OFFRES));
  }

  @Test
  void adresse_non_confirmee_notifiee_sans_email_et_compte_suspendu_ignore() {
    Utilisateur nonConfirme = utilisateur(Role.CLIENT, false);
    Utilisateur suspendu = utilisateur(Role.CLIENT, true);
    suspendu.suspendre(Instant.now());
    utilisateurs.sauvegarder(suspendu);

    service.nouvelleOffre(nonConfirme.getId(), 5L, 1L);
    service.nouvelleOffre(suspendu.getId(), 5L, 1L);

    assertEquals(1, notifications.pour(nonConfirme.getId()).size());
    assertTrue(notifications.pour(suspendu.getId()).isEmpty());
    assertTrue(courriel.envoyes().isEmpty());
  }

  @Test
  void on_ne_marque_lue_que_sa_propre_notification() {
    Utilisateur client = utilisateur(Role.CLIENT, true);
    Utilisateur autre = utilisateur(Role.CLIENT, true);
    service.nouvelleOffre(client.getId(), 5L, 1L);
    Long id = notifications.pour(client.getId()).getFirst().getId();

    assertThrows(RessourceIntrouvableException.class, () -> centre.marquerLue(autre.getId(), id));
    assertTrue(centre.marquerLue(client.getId(), id).estLue());
    assertEquals(0, centre.compterNonLues(client.getId()));
    assertEquals(1, centre.lister(client.getId(), new PageRequete(0, 20)).total());
  }

  @Test
  void une_panne_de_notification_n_echoue_jamais_l_action() {
    Utilisateur client = utilisateur(Role.CLIENT, true);
    NotificationRepository enPanne =
        new FakeNotificationRepository() {
          @Override
          public Notification sauvegarder(Notification notification) {
            throw new IllegalStateException("base indisponible");
          }
        };
    NotificationService fragile =
        new NotificationService(
            utilisateurs, profils, enPanne, preferences, courriel, NotificationsDeTest.LIENS);

    fragile.nouvelleOffre(client.getId(), 5L, 1L);

    assertTrue(courriel.envoyes().isEmpty());
  }

  private Utilisateur utilisateur(Role role, boolean confirme) {
    Utilisateur utilisateur =
        new Utilisateur(
            role + "-" + System.nanoTime() + "@exemple.fr", "hash", "Nom", "Prenom", null, role);
    if (confirme) {
      utilisateur.confirmerEmail(Instant.now());
    }
    return utilisateurs.sauvegarder(utilisateur);
  }
}
