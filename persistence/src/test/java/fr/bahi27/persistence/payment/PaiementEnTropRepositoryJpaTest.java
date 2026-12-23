package fr.bahi27.persistence.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.payment.PaiementEnTrop;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.PaiementRecu;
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
class PaiementEnTropRepositoryJpaTest {

  private static final Instant MAINTENANT = Instant.now().truncatedTo(ChronoUnit.MICROS);

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private PaiementEnTropRepositoryJpa repository;
  @Autowired private PaiementMissionRepositoryJpa paiements;
  @Autowired private JdbcTemplate jdbcTemplate;

  private Long paiementId;

  @BeforeEach
  void preparer() {
    MissionsDeTest missions = new MissionsDeTest(jdbcTemplate);
    missions.vider("paiement_en_trop", "paiement_mission");
    MissionCreee mission = missions.creer("PLANIFIEE");
    paiementId =
        paiements
            .sauvegarder(
                PaiementMission.demander(
                    mission.missionId(),
                    mission.clientId(),
                    mission.profilId(),
                    15_000,
                    MAINTENANT))
            .getId();
  }

  private PaiementEnTrop releve(String paiementExterne) {
    return PaiementEnTrop.relever(
        paiementId,
        new PaiementRecu(paiementId, "cs_2", paiementExterne, 15_000, "eur"),
        PaiementEnTrop.Motif.SECOND_PAIEMENT,
        MAINTENANT);
  }

  @Test
  void un_paiement_en_trop_se_relit_et_garde_son_remboursement() {
    PaiementEnTrop enregistre = repository.sauvegarder(releve("pi_2"));
    enregistre.nouvelleTentative();
    enregistre.constaterRembourse(MAINTENANT);
    repository.sauvegarder(enregistre);

    PaiementEnTrop relu = repository.trouverParPaiementExterne("pi_2").orElseThrow();

    assertThat(relu.getId()).isEqualTo(enregistre.getId());
    assertThat(relu.getPaiementId()).isEqualTo(paiementId);
    assertThat(relu.getMontantCentimes()).isEqualTo(15_000);
    assertThat(relu.getDevise()).isEqualTo("eur");
    assertThat(relu.getStatut()).isEqualTo(PaiementEnTrop.Statut.REMBOURSE);
    assertThat(relu.getTentatives()).isEqualTo(1);
    assertThat(relu.getRembourseLe()).isEqualTo(MAINTENANT);
    assertThat(repository.trouverParId(-1L)).isEmpty();
    assertThat(repository.trouver(new PageRequete(0, 20)).total()).isEqualTo(1);
  }

  @Test
  void le_meme_paiement_du_prestataire_n_est_releve_qu_une_fois() {
    repository.sauvegarder(releve("pi_2"));

    assertThatThrownBy(() -> repository.sauvegarder(releve("pi_2")))
        .isInstanceOf(ConflitDeConcurrenceException.class);
  }
}
