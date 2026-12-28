package fr.bahi27.application.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.audit.FakeAudit;
import fr.bahi27.application.mission.ScenarioMission;
import fr.bahi27.application.notification.FakeNotificationRepository;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.messaging.MessageMission;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.TypeNotification;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MessagerieServiceTest {

  private static final PageRequete PAGE = new PageRequete(0, 20);
  private static final Acteur ADMIN = new Acteur(99L, "203.0.113.9");

  private ScenarioMission scenario;
  private FakeMessageMissionRepository depot;
  private FakeAudit audit;
  private final List<Long[]> prevenus = new ArrayList<>();
  private final FakeNotificationRepository notifications = new FakeNotificationRepository();
  private MessagerieService service;
  private ModerationMessagesService moderation;
  private Long missionId;
  private Long client;
  private Long artisan;

  @BeforeEach
  void preparer() {
    scenario = new ScenarioMission();
    depot = new FakeMessageMissionRepository();
    audit = new FakeAudit();
    service =
        new MessagerieService(
            depot,
            notifications,
            scenario.participation(),
            scenario.transaction,
            (destinataire, message) ->
                prevenus.add(new Long[] {destinataire, message.getMissionId()}));
    moderation = new ModerationMessagesService(depot, notifications, audit, scenario.transaction);
    missionId = scenario.accepter();
    client = scenario.client.getId();
    artisan = scenario.artisan.getId();
  }

  @Test
  void client_et_artisan_echangent_et_l_autre_est_prevenu() {
    service.ecrire(client, true, missionId, "Bonjour, le portail est ouvert");
    service.ecrire(artisan, false, missionId, "Merci, a demain");

    List<MessageMission> lus = service.lire(client, true, missionId, PAGE).elements();

    assertEquals(2, lus.size());
    assertEquals("Merci, a demain", lus.getFirst().getContenu());
    assertEquals(artisan, prevenus.get(0)[0]);
    assertEquals(client, prevenus.get(1)[0]);
    assertEquals(missionId, prevenus.get(1)[1]);
  }

  @Test
  void les_coordonnees_et_la_mission_finie_sont_refusees() {
    assertThrows(
        RegleMetierException.class,
        () -> service.ecrire(client, true, missionId, "Appelez-moi au 06 12 34 56 78"));
    scenario.clientService.annuler(client, missionId);
    RegleMetierException close =
        assertThrows(
            RegleMetierException.class, () -> service.ecrire(client, true, missionId, "Bonjour"));
    assertEquals(MessagerieService.CONVERSATION_CLOSE, close.getMessage());
    assertEquals(0, service.lire(artisan, false, missionId, PAGE).total());
    assertTrue(prevenus.isEmpty());
  }

  @Test
  void autrui_ou_le_mauvais_role_ne_voient_pas_la_conversation() {
    Long intrus = scenario.autreClient.getId();
    assertThrows(
        RessourceIntrouvableException.class, () -> service.lire(intrus, true, missionId, PAGE));
    assertThrows(
        RessourceIntrouvableException.class, () -> service.ecrire(intrus, true, missionId, "Hop"));
    assertThrows(
        RessourceIntrouvableException.class, () -> service.lire(artisan, true, missionId, PAGE));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.lire(scenario.autreArtisan.getId(), false, missionId, PAGE));
  }

  @Test
  void un_signalement_va_a_l_admin_qui_masque_ou_classe() {
    MessageMission grossier = service.ecrire(artisan, false, missionId, "Message grossier");
    MessageMission correct = service.ecrire(artisan, false, missionId, "Message correct");
    assertThrows(
        RegleMetierException.class,
        () -> service.signaler(artisan, false, missionId, grossier.getId()));
    assertThrows(
        RessourceIntrouvableException.class, () -> service.signaler(client, true, missionId, 999L));
    service.signaler(client, true, missionId, grossier.getId());
    service.signaler(client, true, missionId, correct.getId());
    assertEquals(2, moderation.listerSignales(PAGE).total());

    moderation.masquer(ADMIN, grossier.getId());
    moderation.masquer(ADMIN, grossier.getId());
    moderation.classer(ADMIN, correct.getId());

    assertEquals(0, moderation.listerSignales(PAGE).total());
    assertTrue(depot.trouverParId(grossier.getId()).orElseThrow().estMasque());
    assertThrows(RegleMetierException.class, () -> moderation.classer(ADMIN, correct.getId()));
    assertThrows(RessourceIntrouvableException.class, () -> moderation.masquer(ADMIN, 999L));
    assertEquals(
        List.of(ActionAudit.MESSAGE_MASQUE, ActionAudit.SIGNALEMENT_CLASSE),
        audit.evenements().stream().map(e -> e.action()).toList());
  }

  @Test
  void l_auteur_supprime_son_message_meme_mission_finie_et_le_texte_est_efface() {
    MessageMission ecrit = service.ecrire(client, true, missionId, "Je serai en retard");
    scenario.clientService.annuler(client, missionId);

    service.supprimer(client, true, missionId, ecrit.getId());

    MessageMission relu = depot.trouverParId(ecrit.getId()).orElseThrow();
    assertTrue(relu.estSupprime());
    assertEquals(MessageMission.CONTENU_SUPPRIME, relu.getContenu());
  }

  @Test
  void le_message_de_l_autre_ne_se_supprime_pas() {
    MessageMission ecrit = service.ecrire(artisan, false, missionId, "A demain");

    assertThrows(
        RegleMetierException.class,
        () -> service.supprimer(client, true, missionId, ecrit.getId()));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.supprimer(scenario.autreClient.getId(), true, missionId, ecrit.getId()));
    assertEquals("A demain", depot.trouverParId(ecrit.getId()).orElseThrow().getContenu());
  }

  @Test
  void un_message_signale_puis_supprime_reste_lisible_par_l_admin_jusqu_a_sa_decision() {
    MessageMission grossier = service.ecrire(artisan, false, missionId, "Message grossier");
    service.signaler(client, true, missionId, grossier.getId());

    service.supprimer(artisan, false, missionId, grossier.getId());
    MessageMission attendu = moderation.listerSignales(PAGE).elements().getFirst();
    moderation.classer(ADMIN, grossier.getId());

    assertEquals("Message grossier", attendu.getContenu());
    assertEquals(
        MessageMission.CONTENU_SUPPRIME,
        depot.trouverParId(grossier.getId()).orElseThrow().getContenu());
    assertThrows(
        RegleMetierException.class,
        () -> service.signaler(client, true, missionId, grossier.getId()));
  }

  @Test
  void supprimer_ou_masquer_un_message_efface_sa_notification() {
    MessageMission supprime = service.ecrire(artisan, false, missionId, "Je retire ceci");
    MessageMission masque = service.ecrire(artisan, false, missionId, "Propos deplaces");
    for (MessageMission message : List.of(supprime, masque)) {
      notifications.sauvegarder(
          Notification.nouvelle(
              client, TypeNotification.NOUVEAU_MESSAGE, missionId, message.getId(), Instant.now()));
    }

    service.supprimer(artisan, false, missionId, supprime.getId());
    moderation.masquer(ADMIN, masque.getId());

    assertTrue(notifications.pour(client).isEmpty());
  }
}
