package fr.bahi27.web.mission;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.application.mission.AccueilService;
import fr.bahi27.web.common.UtilisateurCourant;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

/** Accueil du client : ses demandes, qui lui a repondu et son prochain rendez-vous. */
class AccueilControllerTest {

  private final ScenarioMission scenario = new ScenarioMission();
  private final AccueilController controller =
      new AccueilController(
          new AccueilService(
              scenario.demandes,
              scenario.offres,
              scenario.missions,
              scenario.profils,
              scenario.profilService,
              null,
              scenario.transaction),
          scenario.photosArtisans);

  @Test
  void le_client_voit_le_nombre_d_offres_le_prix_le_plus_bas_et_les_artisans() {
    AccueilClientReponse accueil = controller.client(requeteDuClient());

    assertThat(accueil.prochainRendezVous()).isNull();
    assertThat(accueil.demandes()).hasSize(1);
    assertThat(accueil.demandes().getFirst().offresEnAttente()).isEqualTo(2);
    assertThat(accueil.demandes().getFirst().prixMinCentimes()).isEqualTo(45_000L);
    assertThat(accueil.demandes().getFirst().artisansEnAttente())
        .extracting("nomAffichage")
        .containsExactlyInAnyOrder("Plomberie Durand", "Plomberie Martin");
  }

  @Test
  void une_offre_acceptee_ne_laisse_plus_d_offre_en_attente() {
    scenario.accepter();

    assertThat(controller.client(requeteDuClient()).demandes().getFirst().offresEnAttente())
        .isZero();
  }

  private MockHttpServletRequest requeteDuClient() {
    MockHttpServletRequest requete = new MockHttpServletRequest();
    requete.setAttribute(UtilisateurCourant.ATTRIBUT_UTILISATEUR, scenario.client);
    return requete;
  }
}
