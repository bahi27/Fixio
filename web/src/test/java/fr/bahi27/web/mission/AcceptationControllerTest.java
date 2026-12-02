package fr.bahi27.web.mission;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.request.StatutOffre;
import fr.bahi27.web.common.UtilisateurCourant;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class AcceptationControllerTest {

  @Test
  void accepter_rend_les_statuts_et_la_mission_creee() {
    ScenarioMission scenario = new ScenarioMission();
    MockHttpServletRequest requete = new MockHttpServletRequest();
    requete.setAttribute(UtilisateurCourant.ATTRIBUT_UTILISATEUR, scenario.client);

    AcceptationReponse reponse =
        new AcceptationController(scenario.missionService)
            .accepter(requete, scenario.demandeId, scenario.offreId);

    Long missionId = scenario.missions.trouverParOffre(scenario.offreId).orElseThrow().getId();
    assertThat(reponse)
        .isEqualTo(
            new AcceptationReponse(
                scenario.offreId,
                scenario.demandeId,
                45_000L,
                StatutOffre.ACCEPTEE,
                StatutDemande.ATTRIBUEE,
                missionId,
                StatutMission.PLANIFIEE));
  }
}
