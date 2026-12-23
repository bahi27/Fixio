package fr.bahi27.persistence.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.FiltrePaiements;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.StatutPaiement;
import fr.bahi27.domain.payment.TypeEvenementPaiement;
import fr.bahi27.persistence.MissionsDeTest;
import fr.bahi27.persistence.MissionsDeTest.MissionCreee;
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
class PaiementMissionRepositoryJpaTest {

  private static final Instant MAINTENANT = Instant.now().truncatedTo(ChronoUnit.MICROS);
  private static final PageRequete PREMIERE = new PageRequete(0, 20);

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private PaiementMissionRepositoryJpa repository;
  @Autowired private EvenementPaiementRepositoryJpa evenements;
  @Autowired private JdbcTemplate jdbcTemplate;

  private MissionsDeTest missions;

  @BeforeEach
  void preparer() {
    missions = new MissionsDeTest(jdbcTemplate);
    missions.vider("paiement_en_trop", "paiement_mission", "evenement_paiement");
  }

  @Test
  void un_paiement_enregistre_se_relit_et_garde_ses_changements() {
    MissionCreee mission = missions.creer("PLANIFIEE");
    PaiementMission enregistre = repository.sauvegarder(demande(mission));
    enregistre.ouvrirSession("cs_test_1");
    enregistre.confirmerPaye("pi_test_1", MAINTENANT);
    repository.sauvegarder(enregistre);

    PaiementMission relu = repository.trouverParMission(mission.missionId()).orElseThrow();

    assertThat(relu.getId()).isEqualTo(enregistre.getId());
    assertThat(relu.getStatut()).isEqualTo(StatutPaiement.PAYE);
    assertThat(relu.getSessionExterne()).isEqualTo("cs_test_1");
    assertThat(relu.getPaiementExterne()).isEqualTo("pi_test_1");
    assertThat(relu.getPayeLe()).isEqualTo(MAINTENANT);
    assertThat(relu.getMontantCentimes()).isEqualTo(15_000);
    assertThat(repository.trouverParId(-1L)).isEmpty();
    assertThat(repository.trouverParPaiementExterne("pi_test_1")).isPresent();
    assertThat(repository.trouverParPaiementExterne("pi_inconnu")).isEmpty();
  }

  @Test
  void un_second_paiement_pour_la_meme_mission_est_refuse() {
    MissionCreee mission = missions.creer("PLANIFIEE");
    repository.sauvegarder(demande(mission));

    assertThatThrownBy(() -> repository.sauvegarder(demande(mission)))
        .isInstanceOf(RegleMetierException.class)
        .hasMessage(PaiementMissionRepositoryJpa.DEJA_DEMANDE);
  }

  @Test
  void le_tableau_de_bord_filtre_par_statut_et_par_litige() {
    PaiementMission enLitige = repository.sauvegarder(demande(missions.creer("PLANIFIEE")));
    enLitige.confirmerPaye("pi_1", MAINTENANT);
    enLitige.signalerLitige(MAINTENANT);
    repository.sauvegarder(enLitige);
    MissionCreee autre = missions.creer("PLANIFIEE");
    repository.sauvegarder(demande(autre));

    assertThat(repository.trouver(new FiltrePaiements(null, null), PREMIERE).total()).isEqualTo(2);
    assertThat(repository.trouver(new FiltrePaiements(null, true), PREMIERE).elements())
        .extracting(PaiementMission::getId)
        .containsExactly(enLitige.getId());
    assertThat(
            repository
                .trouver(new FiltrePaiements(StatutPaiement.EN_ATTENTE, false), PREMIERE)
                .total())
        .isEqualTo(1);
    assertThat(repository.trouverParArtisan(autre.profilId(), PREMIERE).total()).isEqualTo(1);
  }

  @Test
  void un_evenement_n_est_enregistre_qu_une_fois() {
    assertThat(evenements.enregistrerSiNouveau("evt_1", TypeEvenementPaiement.PAYE, MAINTENANT))
        .isTrue();
    assertThat(evenements.enregistrerSiNouveau("evt_1", TypeEvenementPaiement.PAYE, MAINTENANT))
        .isFalse();
    assertThat(evenements.enregistrerSiNouveau("evt_2", TypeEvenementPaiement.IGNORE, MAINTENANT))
        .isTrue();
  }

  private static PaiementMission demande(MissionCreee mission) {
    return PaiementMission.demander(
        mission.missionId(), mission.clientId(), mission.profilId(), 15_000, MAINTENANT);
  }
}
