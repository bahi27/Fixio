package fr.bahi27.persistence.user;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.user.JetonCourriel;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.UsageJeton;
import fr.bahi27.domain.user.Utilisateur;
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
class JetonCourrielRepositoryJpaTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-14T10:00:00.123456Z");

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private JetonCourrielRepositoryJpa repository;

  @Autowired private UtilisateurRepositoryJpa utilisateurRepository;

  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void viderLesTables() {
    jdbcTemplate.update("DELETE FROM jeton_courriel");
    jdbcTemplate.update("DELETE FROM adresse");
    jdbcTemplate.update("DELETE FROM utilisateur");
  }

  @Test
  void sauvegarderPuisRelireDonneLeMemeJeton() {
    Long id = creerUtilisateur("marie@example.com").getId();
    repository.sauvegarder(
        JetonCourriel.nouveau(id, UsageJeton.REINITIALISATION_MOT_DE_PASSE, "emp-1", MAINTENANT));

    JetonCourriel relu = repository.trouverParEmpreinte("emp-1").orElseThrow();

    assertThat(relu.getId()).isNotNull();
    assertThat(relu.getUsage()).isEqualTo(UsageJeton.REINITIALISATION_MOT_DE_PASSE);
    assertThat(relu.getExpireLe()).isEqualTo(MAINTENANT.plusSeconds(3600));
    assertThat(relu.getUtiliseLe()).isNull();
    assertThat(repository.trouverParEmpreinte("inconnue")).isEmpty();
  }

  @Test
  void leJetonDeChangementDAdresseGardeLaNouvelleAdresse() {
    Long id = creerUtilisateur("paul@example.com").getId();
    repository.sauvegarder(
        JetonCourriel.pourNouvelEmail(id, "paul.neuf@example.com", "emp-cible", MAINTENANT));

    JetonCourriel relu = repository.trouverParEmpreinte("emp-cible").orElseThrow();

    assertThat(relu.getUsage()).isEqualTo(UsageJeton.CHANGEMENT_EMAIL);
    assertThat(relu.getEmailCible()).isEqualTo("paul.neuf@example.com");
    assertThat(relu.getExpireLe()).isEqualTo(MAINTENANT.plusSeconds(24 * 3600));
  }

  @Test
  void invaliderOuvertsNeToucheQueLUsageEtLeCompteVises() {
    Long marie = creerUtilisateur("marie@example.com").getId();
    Long paul = creerUtilisateur("paul@example.com").getId();
    enregistrer(marie, UsageJeton.REINITIALISATION_MOT_DE_PASSE, "m-reinit");
    enregistrer(marie, UsageJeton.CONFIRMATION_EMAIL, "m-confirm");
    enregistrer(paul, UsageJeton.REINITIALISATION_MOT_DE_PASSE, "p-reinit");

    repository.invaliderOuverts(marie, UsageJeton.REINITIALISATION_MOT_DE_PASSE, MAINTENANT);

    assertThat(utiliseLe("m-reinit")).isEqualTo(MAINTENANT);
    assertThat(utiliseLe("m-confirm")).isNull();
    assertThat(utiliseLe("p-reinit")).isNull();
  }

  @Test
  void supprimerPourUtilisateurNeTouchePasAuxAutres() {
    Long marie = creerUtilisateur("marie@example.com").getId();
    Long paul = creerUtilisateur("paul@example.com").getId();
    enregistrer(marie, UsageJeton.CONFIRMATION_EMAIL, "m-confirm");
    enregistrer(paul, UsageJeton.CONFIRMATION_EMAIL, "p-confirm");

    repository.supprimerPourUtilisateur(marie);

    assertThat(repository.trouverParEmpreinte("m-confirm")).isEmpty();
    assertThat(repository.trouverParEmpreinte("p-confirm")).isPresent();
  }

  @Test
  void laConfirmationDeLAdresseEstConservee() {
    Utilisateur marie = creerUtilisateur("marie@example.com");
    marie.confirmerEmail(MAINTENANT);

    Utilisateur relu = utilisateurRepository.sauvegarder(marie);

    assertThat(utilisateurRepository.trouverParId(relu.getId()).orElseThrow().getEmailConfirmeLe())
        .isEqualTo(MAINTENANT);
  }

  private void enregistrer(Long utilisateurId, UsageJeton usage, String empreinte) {
    repository.sauvegarder(JetonCourriel.nouveau(utilisateurId, usage, empreinte, MAINTENANT));
  }

  private Instant utiliseLe(String empreinte) {
    return repository.trouverParEmpreinte(empreinte).orElseThrow().getUtiliseLe();
  }

  private Utilisateur creerUtilisateur(String email) {
    return utilisateurRepository.sauvegarder(
        new Utilisateur(
            null,
            email,
            "hash-bcrypt",
            "Dupont",
            "Marie",
            null,
            Role.CLIENT,
            StatutUtilisateur.ACTIF,
            MAINTENANT,
            MAINTENANT));
  }
}
