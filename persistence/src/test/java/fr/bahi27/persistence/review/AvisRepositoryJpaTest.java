package fr.bahi27.persistence.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.review.Avis;
import fr.bahi27.domain.review.NoteArtisan;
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
class AvisRepositoryJpaTest {

  private static final Instant MAINTENANT = Instant.now().truncatedTo(ChronoUnit.MICROS);

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private AvisRepositoryJpa repository;
  @Autowired private JdbcTemplate jdbcTemplate;

  private MissionsDeTest missions;

  @BeforeEach
  void preparer() {
    missions = new MissionsDeTest(jdbcTemplate);
    missions.vider("avis");
  }

  @Test
  void sauvegarderPuisRelireDonneLeMemeAvis() {
    MissionCreee mission = missions.creer("TERMINEE");
    Avis enregistre = repository.sauvegarder(avis(mission, 4, "Soigne"));

    Avis relu = repository.trouverParId(enregistre.getId()).orElseThrow();

    assertThat(relu.getMissionId()).isEqualTo(mission.missionId());
    assertThat(relu.getProfilArtisanId()).isEqualTo(mission.profilId());
    assertThat(relu.getClientId()).isEqualTo(mission.clientId());
    assertThat(relu.getNote()).isEqualTo(4);
    assertThat(relu.getCommentaire()).isEqualTo("Soigne");
    assertThat(relu.getCreeLe()).isEqualTo(MAINTENANT);
    assertThat(repository.trouverParMission(mission.missionId())).isPresent();
    assertThat(repository.trouverParMission(-1L)).isEmpty();
    assertThat(repository.trouverParClient(mission.clientId())).hasSize(1);
  }

  @Test
  void unSecondAvisSurLaMemeMissionEstRefuse() {
    MissionCreee mission = missions.creer("TERMINEE");
    repository.sauvegarder(avis(mission, 4, null));

    assertThatThrownBy(() -> repository.sauvegarder(avis(mission, 1, null)))
        .isInstanceOf(RegleMetierException.class)
        .hasMessage(AvisRepositoryJpa.DEJA_DONNE);
  }

  @Test
  void laMoyenneEtLaListeNeComptentQueLesAvisVisibles() {
    MissionCreee premiere = missions.creer("TERMINEE");
    Long profil = premiere.profilId();
    assertThat(repository.noteDe(profil)).isEqualTo(NoteArtisan.AUCUN_AVIS);
    repository.sauvegarder(avis(premiere, 5, null));
    Avis masque = repository.sauvegarder(avis(autreMissionDuMemeArtisan(premiere), 2, null));
    assertThat(repository.noteDe(profil)).isEqualTo(new NoteArtisan(3.5, 2));

    masque.masquer(MAINTENANT);
    repository.sauvegarder(masque);

    assertThat(repository.noteDe(profil)).isEqualTo(new NoteArtisan(5.0, 1));
    assertThat(repository.trouverVisiblesParArtisan(profil, new PageRequete(0, 20)).elements())
        .extracting(Avis::getNote)
        .containsExactly(5);
    assertThat(repository.trouverTous(new PageRequete(0, 20)).total()).isEqualTo(2);
  }

  @Test
  void laBaseRefuseUneNoteHorsBornes() {
    MissionCreee mission = missions.creer("TERMINEE");
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "INSERT INTO avis (mission_id, profil_artisan_id, client_id, note, cree_le)"
                        + " VALUES (?, ?, ?, 6, now())",
                    mission.missionId(),
                    mission.profilId(),
                    mission.clientId()))
        .hasMessageContaining("ck_avis_note");
  }

  /**
   * Une seconde mission pour le meme artisan : on deplace l'offre de la nouvelle sur son profil.
   */
  private MissionCreee autreMissionDuMemeArtisan(MissionCreee premiere) {
    MissionCreee seconde = missions.creer("TERMINEE");
    jdbcTemplate.update(
        "UPDATE offre SET artisan_id = ? WHERE id = (SELECT offre_id FROM mission WHERE id = ?)",
        premiere.profilId(),
        seconde.missionId());
    return new MissionCreee(
        seconde.clientId(), premiere.artisanId(), premiere.profilId(), seconde.missionId());
  }

  private static Avis avis(MissionCreee mission, int note, String commentaire) {
    return Avis.deposer(
        mission.missionId(), mission.profilId(), mission.clientId(), note, commentaire, MAINTENANT);
  }
}
