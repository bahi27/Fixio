package fr.bahi27.web.mission;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.UtilisateurCourant;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class MissionControllersTest {

  private static final Instant DEMAIN = Instant.now().plus(Duration.ofDays(1));

  private MissionArtisanController artisanController;
  private MissionClientController clientController;
  private MockHttpServletRequest requeteArtisan;
  private MockHttpServletRequest requeteClient;
  private Long missionId;

  @BeforeEach
  void preparer() {
    ScenarioMission scenario = new ScenarioMission();
    artisanController =
        new MissionArtisanController(scenario.artisanService, scenario.photosMission);
    clientController = new MissionClientController(scenario.clientService, scenario.photosMission);
    requeteArtisan = requetePour(scenario.artisan);
    requeteClient = requetePour(scenario.client);
    missionId = scenario.accepter();
  }

  @Test
  void l_artisan_planifie_demarre_et_termine() {
    MissionReponse planifiee =
        artisanController.planifier(requeteArtisan, missionId, new PlanificationRequete(DEMAIN));
    MissionReponse demarree = artisanController.demarrer(requeteArtisan, missionId);
    MissionReponse terminee = artisanController.terminer(requeteArtisan, missionId);

    assertThat(planifiee.datePlanifiee()).isEqualTo(DEMAIN);
    assertThat(planifiee.ville()).isEqualTo("Lyon");
    assertThat(demarree.statut()).isEqualTo(StatutMission.EN_COURS);
    assertThat(demarree.dateDebut()).isNotNull();
    assertThat(terminee.statut()).isEqualTo(StatutMission.TERMINEE);
    assertThat(terminee.dateFin()).isNotNull();
  }

  @Test
  void chacun_annule_avec_sa_route() {
    assertThat(clientController.annuler(requeteClient, missionId).statut())
        .isEqualTo(StatutMission.ANNULEE);
    ScenarioMission autre = new ScenarioMission();
    Long autreMission = autre.accepter();
    assertThat(
            new MissionArtisanController(autre.artisanService, autre.photosMission)
                .annuler(requetePour(autre.artisan), autreMission)
                .statut())
        .isEqualTo(StatutMission.ANNULEE);
  }

  @Test
  void chacun_liste_et_consulte_sa_mission() {
    MissionClientDetailReponse vueClient = clientController.consulter(requeteClient, missionId);
    MissionArtisanDetailReponse vueArtisan = artisanController.consulter(requeteArtisan, missionId);

    assertThat(clientController.lister(requeteClient, null, 0, 20).elements())
        .containsExactly(vueClient.mission());
    assertThat(artisanController.lister(requeteArtisan, null, 0, 20).total()).isEqualTo(1);
    assertThat(vueClient.artisanNomAffichage()).isEqualTo("Plomberie Durand");
    assertThat(vueArtisan.clientPrenom()).isEqualTo("Lea");
    assertThat(vueArtisan.clientPhoto()).isNull();
    assertThat(vueArtisan.adresse())
        .isEqualTo(new AdresseMissionReponse("12 rue des Lilas", "69001", "Lyon", "France"));
  }

  @Test
  void l_adresse_disparait_quand_la_mission_est_finie() {
    clientController.annuler(requeteClient, missionId);

    assertThat(clientController.consulter(requeteClient, missionId).adresse()).isNull();
    assertThat(artisanController.consulter(requeteArtisan, missionId).adresse()).isNull();
  }

  private static MockHttpServletRequest requetePour(Utilisateur utilisateur) {
    MockHttpServletRequest requete = new MockHttpServletRequest();
    requete.setAttribute(UtilisateurCourant.ATTRIBUT_UTILISATEUR, utilisateur);
    return requete;
  }
}
