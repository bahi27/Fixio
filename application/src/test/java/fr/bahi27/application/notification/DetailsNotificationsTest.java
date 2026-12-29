package fr.bahi27.application.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.messaging.FakeMessageMissionRepository;
import fr.bahi27.application.mission.ScenarioMission;
import fr.bahi27.domain.messaging.MessageMission;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.TypeNotification;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DetailsNotificationsTest {

  private static final Instant MAINTENANT = Instant.parse("2030-01-02T10:00:00Z");

  private ScenarioMission scenario;
  private FakeMessageMissionRepository messages;
  private DetailsNotifications details;
  private String titre;

  @BeforeEach
  void preparer() {
    scenario = new ScenarioMission();
    messages = new FakeMessageMissionRepository();
    details =
        new DetailsNotifications(
            messages, scenario.missions, scenario.offres, scenario.demandes, scenario.profils);
    titre = scenario.demandes.trouverParId(scenario.demandeId).orElseThrow().getTitre();
  }

  @Test
  void le_client_lit_le_nom_de_l_artisan_et_le_prix_de_l_offre_recue() {
    NotificationLue lue = seule(scenario.client.getId(), offreRecue());

    assertEquals("Plomberie Durand", lue.nom());
    assertEquals(45_000L, lue.prixCentimes());
    assertEquals(titre, lue.titre());
  }

  @Test
  void un_autre_compte_ne_lit_rien_de_l_offre_d_une_demande_qui_n_est_pas_la_sienne() {
    NotificationLue lue = seule(scenario.autreClient.getId(), offreRecue());

    assertNull(lue.nom());
    assertNull(lue.prixCentimes());
    assertNull(lue.titre());
  }

  @Test
  void l_artisan_lit_le_titre_d_une_nouvelle_demande_tant_qu_elle_est_ouverte() {
    Notification notification =
        Notification.nouvelle(
            scenario.artisan.getId(),
            TypeNotification.NOUVELLE_DEMANDE,
            scenario.demandeId,
            null,
            MAINTENANT);
    assertEquals(titre, seule(scenario.artisan.getId(), notification).titre());

    scenario.accepter();

    assertNull(seule(scenario.artisan.getId(), notification).titre());
  }

  @Test
  void le_client_lit_l_artisan_et_un_extrait_du_message_recu() {
    Long missionId = scenario.accepter();
    MessageMission message = ecrire(missionId, scenario.artisan.getId(), "J'apporte deux modeles.");

    NotificationLue lue = seule(scenario.client.getId(), messageRecu(missionId, message));

    assertEquals("Plomberie Durand", lue.nom());
    assertEquals("J'apporte deux modeles.", lue.extrait());
    assertEquals(titre, lue.titre());
  }

  @Test
  void l_artisan_ne_voit_jamais_le_prenom_du_client_dans_ses_notifications() {
    Long missionId = scenario.accepter();
    MessageMission message =
        ecrire(missionId, scenario.client.getId(), "La cle tourne dans le vide.");

    NotificationLue lue = seule(scenario.artisan.getId(), messageRecu(missionId, message));

    assertNull(lue.nom());
    assertEquals("La cle tourne dans le vide.", lue.extrait());
  }

  @Test
  void un_message_supprime_ou_masque_ne_s_affiche_plus_dans_les_notifications() {
    Long missionId = scenario.accepter();
    MessageMission supprime = ecrire(missionId, scenario.artisan.getId(), "Je retire ceci.");
    supprime.supprimer(scenario.artisan.getId(), MAINTENANT);
    messages.sauvegarder(supprime);
    MessageMission masque = ecrire(missionId, scenario.artisan.getId(), "Propos deplaces.");
    masque.masquer(MAINTENANT);
    messages.sauvegarder(masque);

    List<NotificationLue> lues =
        details.detailler(
            scenario.client.getId(),
            List.of(messageRecu(missionId, supprime), messageRecu(missionId, masque)));

    assertTrue(lues.isEmpty());
  }

  @Test
  void un_long_message_est_coupe_dans_la_notification() {
    Long missionId = scenario.accepter();
    MessageMission message = ecrire(missionId, scenario.artisan.getId(), "a".repeat(200));

    NotificationLue lue = seule(scenario.client.getId(), messageRecu(missionId, message));

    assertEquals("a".repeat(LectureNotification.EXTRAIT_MAX) + "…", lue.extrait());
  }

  private NotificationLue seule(Long lecteurId, Notification notification) {
    List<NotificationLue> lues = details.detailler(lecteurId, List.of(notification));
    assertEquals(1, lues.size());
    return lues.get(0);
  }

  private Notification offreRecue() {
    return new Notification(
        1L,
        scenario.client.getId(),
        TypeNotification.NOUVELLE_OFFRE,
        scenario.demandeId,
        scenario.offreId,
        MAINTENANT,
        null);
  }

  private static Notification messageRecu(Long missionId, MessageMission message) {
    return new Notification(
        2L, 99L, TypeNotification.NOUVEAU_MESSAGE, missionId, message.getId(), MAINTENANT, null);
  }

  private MessageMission ecrire(Long missionId, Long auteurId, String contenu) {
    return messages.sauvegarder(MessageMission.ecrire(missionId, auteurId, contenu, MAINTENANT));
  }
}
