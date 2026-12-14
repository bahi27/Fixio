package fr.bahi27.application.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.bahi27.application.audit.FakeAudit;
import fr.bahi27.application.request.AttributionService;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.TypeNotification;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Chaque changement d'une mission previent l'autre participant, apres la transaction. */
class NotificationsMissionTest {

  private ScenarioMission scenario;
  private Long client;
  private Long artisan;
  private Long missionId;

  @BeforeEach
  void preparer() {
    scenario = new ScenarioMission();
    client = scenario.client.getId();
    artisan = scenario.artisan.getId();
    missionId = scenario.accepter();
  }

  @Test
  void le_client_suit_les_actions_de_l_artisan() {
    scenario.artisanService.planifier(artisan, missionId, Instant.now().plus(Duration.ofDays(1)));
    scenario.artisanService.demarrer(artisan, missionId);
    scenario.artisanService.terminer(artisan, missionId);

    assertEquals(
        List.of(
            TypeNotification.MISSION_TERMINEE,
            TypeNotification.MISSION_DEMARREE,
            TypeNotification.MISSION_PLANIFIEE),
        types(client));
    assertEquals(missionId, scenario.notificationsEnBase.pour(client).getFirst().getCibleId());
  }

  @Test
  void l_artisan_apprend_l_acceptation_puis_l_annulation_par_le_client() {
    scenario.clientService.annuler(client, missionId);

    assertEquals(
        List.of(TypeNotification.MISSION_ANNULEE, TypeNotification.OFFRE_ACCEPTEE), types(artisan));
  }

  @Test
  void une_annulation_par_l_admin_previent_les_deux() {
    new AdministrationMissionService(
            scenario.missions,
            new AttributionService(scenario.demandes, scenario.offres),
            new FakeAudit(),
            scenario.transaction,
            scenario.notifications,
            ReglesPaiement.AUCUNE)
        .annuler(new Acteur(99L, "203.0.113.9"), missionId, "Litige ouvert");

    assertEquals(TypeNotification.MISSION_ANNULEE, types(client).getFirst());
    assertEquals(TypeNotification.MISSION_ANNULEE, types(artisan).getFirst());
  }

  private List<TypeNotification> types(Long utilisateurId) {
    return scenario.notificationsEnBase.pour(utilisateurId).stream()
        .map(Notification::getType)
        .toList();
  }
}
