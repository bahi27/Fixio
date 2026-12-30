package fr.bahi27.persistence.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.catalog.InvitationArtisan;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import java.time.Instant;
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
class InvitationArtisanRepositoryJpaTest {

  private static final Instant EXPIRATION = Instant.parse("2026-12-14T10:00:00Z");
  private static final String SIRET = "10000000000008";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private InvitationArtisanRepositoryJpa repository;
  @Autowired private Transaction transaction;
  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void viderLaTable() {
    jdbcTemplate.update("DELETE FROM invitation_artisan");
  }

  @Test
  void sauvegarderPuisRelireDonneLaMemeInvitation() {
    InvitationArtisan enregistree = repository.sauvegarder(invitation("emp-1"));

    assertThat(enregistree.id()).isNotNull();
    assertThat(repository.trouverParEmpreinte("emp-1")).contains(enregistree);
  }

  @Test
  void remplacerUneInvitationDuMemeSiretTientDansUneTransaction() {
    repository.sauvegarder(invitation("ancienne"));

    transaction.executer(
        () -> {
          repository.supprimerParSiret(SIRET);
          return repository.sauvegarder(invitation("nouvelle"));
        });

    assertThat(repository.trouverParEmpreinte("ancienne")).isEmpty();
    assertThat(repository.trouverParEmpreinte("nouvelle")).isPresent();
  }

  @Test
  void supprimerExpireesGardeCellesQuiSontEncoreValables() {
    repository.sauvegarder(invitation("emp-1"));

    repository.supprimerExpirees(EXPIRATION.minusSeconds(1));
    assertThat(repository.trouverParEmpreinte("emp-1")).isPresent();

    repository.supprimerExpirees(EXPIRATION);
    assertThat(repository.trouverParEmpreinte("emp-1")).isEmpty();
  }

  private InvitationArtisan invitation(String empreinte) {
    Long specialiteId = jdbcTemplate.queryForObject("SELECT min(id) FROM specialite", Long.class);
    return new InvitationArtisan(
        null, empreinte, SIRET, "0611223344", "Plomberie Durand", "Lyon", specialiteId, EXPIRATION);
  }
}
