package fr.bahi27.persistence.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(classes = PersistenceTestConfiguration.class)
@Testcontainers
class JetonRepositoryJpaTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private JetonRepositoryJpa repository;

  @Autowired private UtilisateurRepositoryJpa utilisateurRepository;

  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void viderLesTables() {
    jdbcTemplate.update("DELETE FROM jeton");
    jdbcTemplate.update("DELETE FROM adresse");
    jdbcTemplate.update("DELETE FROM utilisateur");
  }

  @Test
  void sauvegarderPuisRelireDonneLeMemeJeton() {
    Long utilisateurId = creerUtilisateur("marie@example.com").getId();
    Instant creation = Instant.parse("2026-03-01T08:00:00.123456Z");
    Jeton jeton = new Jeton(utilisateurId, "empreinte-abc", creation, creation.plusSeconds(3600));

    Jeton enregistre = repository.sauvegarder(jeton);
    Jeton relu = repository.trouverParEmpreinte("empreinte-abc").orElseThrow();

    assertThat(enregistre.getId()).isNotNull();
    assertThat(relu.getUtilisateurId()).isEqualTo(utilisateurId);
    assertThat(relu.getEmpreinte()).isEqualTo("empreinte-abc");
    assertThat(relu.getCreeLe()).isEqualTo(creation);
    assertThat(relu.getExpireLe()).isEqualTo(creation.plusSeconds(3600));
    assertThat(relu.getRevoqueLe()).isNull();
    assertThat(relu.estValide(creation)).isTrue();
  }

  @Test
  void empreinteInconnueRenvoieVide() {
    assertThat(repository.trouverParEmpreinte("inconnue")).isEmpty();
  }

  @Test
  void supprimerTousPourUtilisateurNeTouchePasAuxAutres() {
    Long marie = creerUtilisateur("marie@example.com").getId();
    Long paul = creerUtilisateur("paul@example.com").getId();
    repository.sauvegarder(unJeton(marie, "empreinte-marie"));
    repository.sauvegarder(unJeton(paul, "empreinte-paul"));

    repository.supprimerTousPourUtilisateur(marie);

    assertThat(repository.trouverParEmpreinte("empreinte-marie")).isEmpty();
    assertThat(repository.trouverParEmpreinte("empreinte-paul")).isPresent();
  }

  @Test
  void empreinteDejaUtiliseeEstRefusee() {
    Long marie = creerUtilisateur("marie@example.com").getId();
    repository.sauvegarder(unJeton(marie, "empreinte-doublon"));

    assertThatThrownBy(() -> repository.sauvegarder(unJeton(marie, "empreinte-doublon")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void jetonRevoqueNestPlusValide() {
    Long marie = creerUtilisateur("marie@example.com").getId();
    Jeton jeton = unJeton(marie, "empreinte-revoquee");
    Jeton enregistre = repository.sauvegarder(jeton);
    Instant maintenant = enregistre.getCreeLe().plusSeconds(60);

    enregistre.revoquer(maintenant);
    Jeton relu = repository.sauvegarder(enregistre);

    assertThat(relu.getRevoqueLe()).isEqualTo(maintenant);
    assertThat(relu.estValide(maintenant)).isFalse();
  }

  @Test
  void supprimerParEmpreinteEffaceUnSeulJeton() {
    Long utilisateurId = creerUtilisateur("lea@example.com").getId();
    repository.sauvegarder(unJeton(utilisateurId, "empreinte-a-effacer"));
    repository.sauvegarder(unJeton(utilisateurId, "empreinte-a-garder"));

    repository.supprimerParEmpreinte("empreinte-a-effacer");

    assertThat(repository.trouverParEmpreinte("empreinte-a-effacer")).isEmpty();
    assertThat(repository.trouverParEmpreinte("empreinte-a-garder")).isPresent();
  }

  @Test
  void supprimerExpiresNeTouchePasAuxJetonsValides() {
    Instant maintenant = Instant.now();
    Long utilisateurId = creerUtilisateur("noe@example.com").getId();
    repository.sauvegarder(
        new Jeton(
            utilisateurId,
            "empreinte-perimee",
            maintenant.minusSeconds(7200),
            maintenant.minusSeconds(60)));
    repository.sauvegarder(
        new Jeton(utilisateurId, "empreinte-valide", maintenant, maintenant.plusSeconds(3600)));

    repository.supprimerExpires(maintenant);

    assertThat(repository.trouverParEmpreinte("empreinte-perimee")).isEmpty();
    assertThat(repository.trouverParEmpreinte("empreinte-valide")).isPresent();
  }

  private Jeton unJeton(Long utilisateurId, String empreinte) {
    Instant creation = Instant.parse("2026-03-01T08:00:00.000001Z");
    return new Jeton(utilisateurId, empreinte, creation, creation.plusSeconds(3600));
  }

  private Utilisateur creerUtilisateur(String email) {
    Instant creation = Instant.parse("2026-03-01T07:00:00.000001Z");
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
            creation,
            creation));
  }
}
